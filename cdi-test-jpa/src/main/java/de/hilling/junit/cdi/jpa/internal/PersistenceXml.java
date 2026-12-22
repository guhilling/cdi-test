package de.hilling.junit.cdi.jpa.internal;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import de.hilling.junit.cdi.CdiTestException;

/**
 * The few settings of a persistence unit that cdi-test needs before the provider creates the unit, read from
 * {@code META-INF/persistence.xml}.
 */
final class PersistenceXml {
    private static final String RESOURCE = "META-INF/persistence.xml";

    private PersistenceXml() {
    }

    /**
     * A persistence unit as written in {@code persistence.xml}.
     *
     * @param name          name of the unit.
     * @param jta           true if the unit is a JTA unit.
     * @param jtaDataSource the {@code jta-data-source} element, or null.
     * @param properties    the {@code properties} of the unit.
     */
    record Unit(String name, boolean jta, String jtaDataSource, Map<String, String> properties) {

        /**
         * @param names names of a setting, the preferred one first.
         * @return the value of the first name that is set, or null.
         */
        String property(String... names) {
            for (String name : names) {
                String value = properties.get(name);
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
            return null;
        }
    }

    /**
     * Find the unit with the given name in all {@code META-INF/persistence.xml} files on the class path. The first
     * one found is used.
     *
     * @param unitName name of the persistence unit.
     * @return the unit, empty if no file defines it.
     */
    static Optional<Unit> find(String unitName) {
        try {
            Enumeration<URL> resources = classLoader().getResources(RESOURCE);
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                Optional<Unit> unit = find(url, unitName);
                if (unit.isPresent()) {
                    return unit;
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new CdiTestException("reading " + RESOURCE + " failed", e);
        }
    }

    /**
     * All units in all {@code META-INF/persistence.xml} files on the class path. For a name that is defined more than
     * once, the first one found counts, as in {@link #find(String)}.
     *
     * @return the units, in the order of the files and of the units in them.
     */
    static List<Unit> all() {
        Map<String, Unit> units = new LinkedHashMap<>();
        try {
            Enumeration<URL> resources = classLoader().getResources(RESOURCE);
            while (resources.hasMoreElements()) {
                NodeList nodes = parse(resources.nextElement()).getDocumentElement().getChildNodes();
                for (int i = 0; i < nodes.getLength(); i++) {
                    if (isElement(nodes.item(i), "persistence-unit")) {
                        Element unit = (Element) nodes.item(i);
                        String name = unit.getAttribute("name");
                        units.computeIfAbsent(name, n -> readUnit(n, unit));
                    }
                }
            }
        } catch (IOException e) {
            throw new CdiTestException("reading " + RESOURCE + " failed", e);
        }
        return new ArrayList<>(units.values());
    }

    private static Optional<Unit> find(URL url, String unitName) {
        Document document = parse(url);
        NodeList units = document.getDocumentElement().getChildNodes();
        for (int i = 0; i < units.getLength(); i++) {
            if (isElement(units.item(i), "persistence-unit")) {
                Element unit = (Element) units.item(i);
                if (unitName.equals(unit.getAttribute("name"))) {
                    return Optional.of(readUnit(unitName, unit));
                }
            }
        }
        return Optional.empty();
    }

    private static Unit readUnit(String unitName, Element unit) {
        String jtaDataSource = null;
        Map<String, String> properties = new LinkedHashMap<>();
        NodeList children = unit.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (isElement(child, "jta-data-source")) {
                jtaDataSource = child.getTextContent().trim();
            } else if (isElement(child, "properties")) {
                NodeList propertyNodes = child.getChildNodes();
                for (int j = 0; j < propertyNodes.getLength(); j++) {
                    if (isElement(propertyNodes.item(j), "property")) {
                        Element property = (Element) propertyNodes.item(j);
                        properties.put(property.getAttribute("name"), property.getAttribute("value"));
                    }
                }
            }
        }
        String transactionType = properties.getOrDefault("jakarta.persistence.transactionType",
                                                         unit.getAttribute("transaction-type"));
        boolean jta = "JTA".equalsIgnoreCase(transactionType.trim());
        return new Unit(unitName, jta, jtaDataSource == null || jtaDataSource.isEmpty() ? null : jtaDataSource,
                        properties);
    }

    private static boolean isElement(Node node, String name) {
        if (node.getNodeType() != Node.ELEMENT_NODE) {
            return false;
        }
        String localName = node.getLocalName() != null ? node.getLocalName() : node.getNodeName();
        return name.equals(localName);
    }

    private static Document parse(URL url) {
        try (InputStream input = url.openStream()) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(input);
        } catch (IOException | ParserConfigurationException | SAXException e) {
            throw new CdiTestException("reading " + url + " failed", e);
        }
    }

    private static ClassLoader classLoader() {
        ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
        return contextClassLoader != null ? contextClassLoader : PersistenceXml.class.getClassLoader();
    }
}
