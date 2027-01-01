package com.defha.apklab.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Merges Android res/ directories (app first, then AAR libraries in the
 * order given) into one directory that aapt2 can compile/link without
 * duplicate-resource conflicts.
 *
 * Priority is deterministic: the first definition wins. The app's own
 * resources are passed first, so they override libraries exactly like
 * Gradle. Among libraries, earlier ones win over later ones.
 *
 * values* XML files are merged element by element keyed by tag+name
 * (attr, declare-styleable, style, string, color, dimen, id items...).
 * A repeated declare-styleable keeps one definition whose attr children
 * are the union of both, first definition winning per attr. Every other
 * repeated definition is dropped and counted. Non-values files are
 * copied first-wins by relative path.
 */
public final class ResMerger {

    public static final class Result {
        public int filesCopied;
        public int valuesKept;
        public int duplicatesDropped;
    }

    private ResMerger() {}

    public static Result merge(List<File> resDirsInPriorityOrder, File outDir)
            throws Exception {
        Result result = new Result();
        if (!outDir.exists()) outDir.mkdirs();
        // valuesDirName -> merged document being built
        Map<String, Document> valuesDocs = new HashMap<String, Document>();
        Map<String, Set<String>> seenKeys = new HashMap<String, Set<String>>();
        Map<String, Map<String, Element>> styleables =
                new HashMap<String, Map<String, Element>>();
        Set<String> copiedPaths = new HashSet<String>();

        for (File resDir : resDirsInPriorityOrder) {
            if (resDir == null || !resDir.isDirectory()) continue;
            List<File> files = new ArrayList<File>();
            collect(resDir, files);
            Collections.sort(files);
            for (File f : files) {
                String rel = resDir.toURI().relativize(f.toURI()).getPath();
                String top = rel.contains("/")
                        ? rel.substring(0, rel.indexOf('/')) : rel;
                if (top.startsWith("values") && rel.endsWith(".xml")) {
                    mergeValuesFile(f, top, valuesDocs, seenKeys,
                            styleables, result);
                } else if (copiedPaths.add(rel)) {
                    File dst = new File(outDir, rel);
                    dst.getParentFile().mkdirs();
                    copy(f, dst);
                    result.filesCopied++;
                } else {
                    result.duplicatesDropped++;
                }
            }
        }

        for (Map.Entry<String, Document> e : valuesDocs.entrySet()) {
            File dir = new File(outDir, e.getKey());
            dir.mkdirs();
            File out = new File(dir, "values.xml");
            Transformer tr = TransformerFactory.newInstance()
                    .newTransformer();
            tr.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            tr.setOutputProperty(OutputKeys.INDENT, "yes");
            OutputStream os = new FileOutputStream(out);
            try {
                tr.transform(new DOMSource(e.getValue()),
                        new StreamResult(os));
            } finally {
                os.close();
            }
        }
        return result;
    }

    private static void mergeValuesFile(File f, String valuesDir,
            Map<String, Document> docs,
            Map<String, Set<String>> seenKeys,
            Map<String, Map<String, Element>> styleables,
            Result result) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document src = db.parse(f);
        Document dst = docs.get(valuesDir);
        if (dst == null) {
            dst = db.newDocument();
            Element root = dst.createElement("resources");
            dst.appendChild(root);
            docs.put(valuesDir, dst);
            seenKeys.put(valuesDir, new HashSet<String>());
            styleables.put(valuesDir, new HashMap<String, Element>());
        }
        Element dstRoot = dst.getDocumentElement();
        Element srcRoot = src.getDocumentElement();
        // carry namespace declarations (xmlns:app etc.) first-wins
        NamedNodeMap rootAttrs = srcRoot.getAttributes();
        for (int i = 0; i < rootAttrs.getLength(); i++) {
            Node a = rootAttrs.item(i);
            if (!dstRoot.hasAttribute(a.getNodeName())) {
                dstRoot.setAttribute(a.getNodeName(), a.getNodeValue());
            }
        }
        Set<String> seen = seenKeys.get(valuesDir);
        NodeList kids = srcRoot.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n.getNodeType() != Node.ELEMENT_NODE) continue;
            Element el = (Element) n;
            String tag = el.getTagName();
            String name = el.getAttribute("name");
            String type = el.getAttribute("type");
            String key = tag + "|" + type + "|" + name;
            if (name.length() == 0) {
                // unnamed element: keep as-is
                dstRoot.appendChild(dst.importNode(el, true));
                result.valuesKept++;
                continue;
            }
            if ("declare-styleable".equals(tag)) {
                Element existing = styleables.get(valuesDir).get(name);
                if (existing == null) {
                    Element imported =
                            (Element) dst.importNode(el, true);
                    dstRoot.appendChild(imported);
                    styleables.get(valuesDir).put(name, imported);
                    seen.add(key);
                    result.valuesKept++;
                } else {
                    // union of attr children, first definition wins
                    Set<String> have = new HashSet<String>();
                    NodeList ek = existing.getChildNodes();
                    for (int j = 0; j < ek.getLength(); j++) {
                        if (ek.item(j).getNodeType()
                                == Node.ELEMENT_NODE) {
                            have.add(((Element) ek.item(j))
                                    .getAttribute("name"));
                        }
                    }
                    NodeList sk = el.getChildNodes();
                    for (int j = 0; j < sk.getLength(); j++) {
                        Node c = sk.item(j);
                        if (c.getNodeType() != Node.ELEMENT_NODE) continue;
                        String an = ((Element) c).getAttribute("name");
                        if (have.add(an)) {
                            existing.appendChild(dst.importNode(c, true));
                        } else {
                            result.duplicatesDropped++;
                        }
                    }
                    result.duplicatesDropped++;
                }
                continue;
            }
            if (seen.add(key)) {
                dstRoot.appendChild(dst.importNode(el, true));
                result.valuesKept++;
            } else {
                result.duplicatesDropped++;
            }
        }
    }

    private static void collect(File dir, List<File> out) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collect(k, out);
            else out.add(k);
        }
    }

    private static void copy(File src, File dst) throws IOException {
        InputStream in = new FileInputStream(src);
        try {
            OutputStream os = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            } finally {
                os.close();
            }
        } finally {
            in.close();
        }
    }
}
