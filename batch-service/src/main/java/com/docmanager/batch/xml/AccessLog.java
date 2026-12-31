package com.docmanager.batch.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Inhalt einer Zugriffslog-Datei. Die Regeln für das Format stehen in access-log.xsd. */
@Getter
@XmlRootElement(name = "accessLog")
@XmlAccessorType(XmlAccessType.FIELD)
public class AccessLog {

    @XmlAttribute
    private String source;

    @XmlAttribute
    @XmlJavaTypeAdapter(LocalDateAdapter.class)
    private LocalDate date;

    @XmlElement(name = "access")
    private List<Access> accesses = new ArrayList<>();

    @Getter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Access {

        @XmlAttribute
        private UUID documentId;

        @XmlAttribute
        private int count;
    }

    /** JAXB kennt LocalDate nicht von selbst. */
    static class LocalDateAdapter extends XmlAdapter<String, LocalDate> {

        @Override
        public LocalDate unmarshal(String value) {
            return LocalDate.parse(value);
        }

        @Override
        public String marshal(LocalDate value) {
            return value.toString();
        }
    }
}
