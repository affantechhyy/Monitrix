package com.monitoring.backend.items.config;

import com.monitoring.backend.items.model.ItemDefinition;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import org.w3c.dom.*;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import java.io.InputStream;
import java.util.*;

@Component
public class ItemXmlLoader {

    private static final String XML_PATH =
            "zabbix-config/Items.xml";

    public List<ItemDefinition> loadItems() {

        try (InputStream input =
                     new ClassPathResource(XML_PATH).getInputStream()) {

            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            factory.setFeature(
                    XMLConstants.FEATURE_SECURE_PROCESSING, true);

            factory.setFeature(
                    "http://apache.org/xml/features/disallow-doctype-decl",
                    true);

            factory.setFeature(
                    "http://xml.org/sax/features/external-general-entities",
                    false);

            factory.setFeature(
                    "http://xml.org/sax/features/external-parameter-entities",
                    false);

            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            Document document =
                    factory.newDocumentBuilder().parse(input);

            Element root = document.getDocumentElement();

            if (!"items".equals(root.getTagName())) {
                throw new IllegalArgumentException(
                        "Root XML element must be <items>");
            }

            NodeList nodes = root.getElementsByTagName("item");

            List<ItemDefinition> items = new ArrayList<>();

            Set<String> uniqueKeys = new HashSet<>();

            for (int i = 0; i < nodes.getLength(); i++) {

                Element element = (Element) nodes.item(i);

                String host = requiredText(
                        element, "hostTechnicalName");

                String name = requiredText(element, "name");

                String key = requiredText(element, "key");

                int type = Integer.parseInt(
                        getText(element, "type", "0"));

                int valueType = Integer.parseInt(
                        getText(element, "valueType", "3"));

                String delay = getText(
                        element, "delay", "60s");

                String history = getText(
                        element, "history", "7d");

                String trends = getText(
                        element, "trends", "365d");

                String description = getText(
                        element, "description", "");

                boolean enabled = Boolean.parseBoolean(
                        getText(element, "enabled", "true"));

                if (type != 0) {
                    throw new IllegalArgumentException(
                            "Only Zabbix agent item type 0 is currently supported: "
                                    + key);
                }

                if (valueType < 0 || valueType > 4) {
                    throw new IllegalArgumentException(
                            "Invalid value type for item: " + key);
                }

                String uniqueKey = host + "|" + key;

                if (!uniqueKeys.add(uniqueKey)) {
                    throw new IllegalArgumentException(
                            "Duplicate item key for host: " + uniqueKey);
                }

                items.add(new ItemDefinition(
                        host,
                        name,
                        key,
                        type,
                        valueType,
                        delay,
                        history,
                        trends,
                        description,
                        enabled
                ));
            }

            return List.copyOf(items);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Failed to load item configuration from " + XML_PATH,
                    e
            );
        }
    }

    private String requiredText(Element parent, String tagName) {

        String value = getText(parent, tagName, "");

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required XML value: " + tagName);
        }

        return value;
    }

    private String getText(
            Element parent,
            String tagName,
            String defaultValue) {

        NodeList nodes = parent.getChildNodes();

        for (int i = 0; i < nodes.getLength(); i++) {

            Node node = nodes.item(i);

            if (node instanceof Element element
                    && tagName.equals(element.getTagName())) {

                String value = element.getTextContent();

                return value == null
                        ? defaultValue
                        : value.trim();
            }
        }

        return defaultValue;
    }
}
