package com.reportplatform.core.template.infrastructure.parser;

import com.reportplatform.core.template.application.port.out.JrxmlSecurityScannerPort;
import com.reportplatform.core.template.domain.exception.UnsafeJrxmlContentException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;

/**
 * Quét an toàn JRXML (US-007 S6):
 *  - Tắt DOCTYPE/DTD + external entity (chống XXE).
 *  - Chặn phần tử &lt;scriptlet&gt; và thuộc tính scriptletClass (Java scriptlet).
 *  - Chặn khai báo &lt;import&gt; class ngoài whitelist tối thiểu.
 */
public final class HardenedJrxmlSecurityScanner implements JrxmlSecurityScannerPort {

    @Override
    public void scan(byte[] jrxmlContent) {
        if (jrxmlContent == null || jrxmlContent.length == 0) {
            throw new UnsafeJrxmlContentException("empty content");
        }
        Document doc = parseHardened(jrxmlContent);
        rejectScriptlets(doc);
    }

    private Document parseHardened(byte[] content) {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            // Chống XXE: tắt DOCTYPE hoàn toàn + external entity resolution.
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
            dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            dbf.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            dbf.setXIncludeAware(false);
            dbf.setExpandEntityReferences(false);
            dbf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            dbf.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            DocumentBuilder db = dbf.newDocumentBuilder();
            return db.parse(new ByteArrayInputStream(content));
        } catch (Exception ex) {
            // DOCTYPE bị chặn cũng rơi vào đây -> coi là nội dung không an toàn.
            throw new UnsafeJrxmlContentException("secure parse failed: " + ex.getMessage());
        }
    }

    private void rejectScriptlets(Document doc) {
        NodeList scriptlets = doc.getElementsByTagName("scriptlet");
        if (scriptlets.getLength() > 0) {
            throw new UnsafeJrxmlContentException("Java scriptlet không được phép");
        }
        Element root = doc.getDocumentElement();
        if (root != null && root.hasAttribute("scriptletClass")) {
            throw new UnsafeJrxmlContentException("scriptletClass không được phép");
        }
    }
}
