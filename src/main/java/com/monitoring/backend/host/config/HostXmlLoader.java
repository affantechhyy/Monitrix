package com.monitoring.backend.host.config;

import com.monitoring.backend.host.model.HostDefinition;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.*;

@Component
public class HostXmlLoader {

    private static final String XML_PATH =
            "zabbix-config/Hosts.xml";

    public List<HostDefinition> loadHosts() {

        try (InputStream input =   new ClassPathResource(XML_PATH).getInputStream()) {

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            // Secure XML parsing
            factory.setFeature( XMLConstants.FEATURE_SECURE_PROCESSING, true);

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

            Document document = factory.newDocumentBuilder().parse(input);

            Element root = document.getDocumentElement();

            if (!"hosts".equals(root.getTagName())) {
                throw new IllegalArgumentException(
                        "Root XML element must be <hosts>");
            }

            NodeList nodes = root.getElementsByTagName("host");

            List<HostDefinition> hosts = new ArrayList<>();
            Set<String> technicalNames = new HashSet<>();

            for (int i = 0; i < nodes.getLength(); i++) {

                Element hostElement = (Element) nodes.item(i);

                String technicalName = requiredText(hostElement, "technicalName");

                String visibleName = requiredText(hostElement, "visibleName");

                String groupName = requiredText(hostElement, "groupName");

                Element interfaceElement =  getRequiredElement(hostElement, "interface");

                String interfaceType = getText(interfaceElement, "type", "agent");

                boolean useIp = Boolean.parseBoolean(
                        getText(interfaceElement, "useIp", "true"));

                String ip = getText(interfaceElement, "ip", "");
                String dns = getText(interfaceElement, "dns", "");

                int port = Integer.parseInt(
                        getText(interfaceElement, "port", "10050"));

                String description =
                        getText(hostElement, "description", "");

                boolean enabled = Boolean.parseBoolean(
                        getText(hostElement, "enabled", "true"));

                if (port < 1 || port > 65535) {
                    throw new IllegalArgumentException(
                            "Invalid agent port for " + technicalName);
                }

                if (useIp && ip.isBlank()) {
                    throw new IllegalArgumentException(
                            "IP is required for " + technicalName);
                }

                if (!useIp && dns.isBlank()) {
                    throw new IllegalArgumentException(
                            "DNS is required for " + technicalName);
                }

                if (!"agent".equalsIgnoreCase(interfaceType)) {
                    throw new IllegalArgumentException(
                            "Unsupported interface type: " + interfaceType);
                }

                if (!technicalNames.add(technicalName)) {
                    throw new IllegalArgumentException(
                            "Duplicate host technical name: " + technicalName);
                }

                hosts.add(new HostDefinition(
                        technicalName,
                        visibleName,
                        groupName,
                        interfaceType,
                        useIp,
                        ip,
                        dns,
                        port,
                        description,
                        enabled
                ));
            }

            return List.copyOf(hosts);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to load host configuration from " + XML_PATH,
                    e
            );
        }
    }

    private Element getRequiredElement( Element parent, String tagName) {

        Element element = getOptionalElement(parent, tagName);

        if (element == null) {
            throw new IllegalArgumentException(
                    "Missing XML element: " + tagName);
        }

        return element;
    }

    private Element getOptionalElement( Element parent, String tagName) {

        NodeList children = parent.getChildNodes();

        for (int i = 0; i < children.getLength(); i++) {

            Node node = children.item(i);

            if (node instanceof Element element
                    && tagName.equals(element.getTagName())) {
                return element;
            }
        }

        return null;
    }

    private String requiredText(Element parent, String tagName) {

        String value = getText(parent, tagName, "");

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required XML value: " + tagName);
        }

        return value;
    }

    private String getText(  Element parent, String tagName,String defaultValue) {

        Element element = getOptionalElement(parent, tagName);

        if (element == null) {
            return defaultValue;
        }

        String value = element.getTextContent();

        return value == null ? defaultValue : value.trim();
    }
}
