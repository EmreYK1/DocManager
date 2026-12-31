package com.docmanager.batch.config;

import com.docmanager.batch.xml.AccessLog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;

@Configuration
public class XmlConfig {

    /** Lehnt alles ab, was nicht zum XSD passt. DTDs sind ausgeschaltet (Standard), das schützt vor XXE. */
    @Bean
    Jaxb2Marshaller accessLogMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setClassesToBeBound(AccessLog.class);
        marshaller.setSchema(new ClassPathResource("xsd/access-log.xsd"));
        return marshaller;
    }
}
