package com.aurenor.payments.iso20022;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Hardened DOM parsing and small navigation helpers for ISO 20022 documents. */
final class XmlSupport {

    private XmlSupport() {
    }

    /**
     * Parses untrusted XML with DTDs and external entities disabled (prevents XXE and entity expansion).
     */
    static Document parse(InputStream xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(null);
            return builder.parse(xml);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new Iso20022Exception("Message is not well-formed XML: " + e.getMessage(), e);
        }
    }

    /** First direct child element with the given local name, or null. */
    static Element child(Element parent, String localName) {
        if (parent == null) {
            return null;
        }
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node instanceof Element el && localName.equals(el.getLocalName())) {
                return el;
            }
        }
        return null;
    }

    /** All direct child elements with the given local name. */
    static List<Element> children(Element parent, String localName) {
        List<Element> result = new ArrayList<>();
        if (parent == null) {
            return result;
        }
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node instanceof Element el && localName.equals(el.getLocalName())) {
                result.add(el);
            }
        }
        return result;
    }

    /** Follows a path of child element names and returns the trimmed text, or null if any step is missing. */
    static String text(Element start, String... path) {
        Element current = start;
        for (String step : path) {
            current = child(current, step);
            if (current == null) {
                return null;
            }
        }
        String value = current.getTextContent();
        return value == null ? null : value.trim();
    }

    static Element path(Element start, String... path) {
        Element current = start;
        for (String step : path) {
            current = child(current, step);
            if (current == null) {
                return null;
            }
        }
        return current;
    }
}
