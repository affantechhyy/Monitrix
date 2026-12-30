
package com.monitoring.backend.triggers.config;

import com.monitoring.backend.triggers.model.TriggerDefinition;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import org.w3c.dom.*;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import java.io.InputStream;
import java.util.*;

@Component
public class TriggerXmlLoader {

    private static final String XML_PATH =
            "zabbix-config/triggers.xml";

    public List<TriggerDefinition> loadTriggers() {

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

            if (!"triggers".equals(root.getTagName())) {
                throw new IllegalArgumentException(
                        "Root element must be <triggers>");
            }

            NodeList nodes = root.getChildNodes();

            List<TriggerDefinition> triggers = new ArrayList<>();

            Set<String> configIds = new HashSet<>();

            for (int i = 0; i < nodes.getLength(); i++) {

                Node node = nodes.item(i);

                if (!(node instanceof Element element)
                        || !"trigger".equals(element.getTagName())) {
                    continue;
                }

                String configId =
                        requiredText(element, "configId");

                String hostName =
                        requiredText(element, "hostTechnicalName");

                String description =
                        requiredText(element, "description");

                String expression =
                        requiredText(element, "expression");

                String recoveryExpression =
                        getText(element, "recoveryExpression", "");

                int priority = Integer.parseInt(
                        getText(element, "priority", "0"));

                boolean enabled = Boolean.parseBoolean(
                        getText(element, "enabled", "true"));

                String comments =
                        getText(element, "comments", "");

                if (!configIds.add(configId)) {
                    throw new IllegalArgumentException(
                            "Duplicate trigger configId: " + configId);
                }

                if (priority < 0 || priority > 5) {
                    throw new IllegalArgumentException(
                            "Invalid trigger priority for: " + configId);
                }

                triggers.add(new TriggerDefinition(
                        configId,
                        hostName,
                        description,
                        expression,
                        recoveryExpression,
                        priority,
                        enabled,
                        comments
                ));
            }

            return List.copyOf(triggers);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Failed to load trigger configuration from "
                            + XML_PATH,
                    e
            );
        }
    }

    private String requiredText(Element parent, String tagName) {

        String value = getText(parent, tagName, "");

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required XML field: " + tagName);
        }

        return value;
    }

    private String getText(
            Element parent,
            String tagName,
            String defaultValue) {

        NodeList children = parent.getChildNodes();

        for (int i = 0; i < children.getLength(); i++) {

            Node node = children.item(i);

            if (node instanceof Element element
                    && tagName.equals(element.getTagName())) {

                return element.getTextContent().trim();
            }
        }

        return defaultValue;
    }
}
