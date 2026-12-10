package org.fz.nettyx.starter.config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.fz.nettyx.exception.StructDefinitionException;
import org.fz.nettyx.serializer.schema.SchemaContext;
import org.fz.nettyx.serializer.schema.SchemaSerializer;
import org.fz.nettyx.starter.annotation.EnableSchemaScan;
import org.junit.Test;
import org.springframework.beans.factory.BeanDefinitionStoreException;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotationMetadata;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SchemaSerializerConfigurationTest {

    @Test
    public void loadsXmlSchemasIntoSpringContext() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(TestApplication.class)) {
            SchemaContext schemaContext = context.getBean(SchemaContext.class);

            assertNotNull(schemaContext.require("xml.XmlPacket"));
        }
    }

    @Test
    public void acceptsRepeatedXmlLocationDeclaredByMultipleConfigurationClasses() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(TestApplication.class,
                                                            XmlSchemaApplication.class)) {
            SchemaContext schemaContext = context.getBean(SchemaContext.class);

            assertNotNull(schemaContext.require("xml.XmlPacket"));
        }
    }

    @Test
    public void roundTripsXmlPayloads() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(TestApplication.class)) {
            SchemaContext schemaContext = context.getBean(SchemaContext.class);

            assertRoundTrip(schemaContext, "xml.XmlPacket");
        }
    }

    @Test
    public void loadsTypesBeforeStructuresAcrossConfigurationClasses() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(CustomSchemaApplication.class,
                                                            CustomTypeApplication.class)) {
            SchemaContext schemaContext = context.getBean(SchemaContext.class);

            assertEquals(3, schemaContext.fixedSizeOf(schemaContext.require("custom.Packet")));
            assertRoundTrip(schemaContext, "custom.Packet");
        }
    }

    @Test
    public void ignoresDuplicateSchemaLocations() {
        DefaultListableBeanFactory registry = new DefaultListableBeanFactory();
        SchemaSerializerConfiguration registrar = new SchemaSerializerConfiguration();
        AnnotationMetadata metadata = AnnotationMetadata.introspect(XmlSchemaApplication.class);

        registrar.registerBeanDefinitions(metadata, registry);
        registrar.registerBeanDefinitions(metadata, registry);

        assertEquals(1, registry.getBeanDefinitionCount());
    }

    @Test
    public void rejectsSchemaRegistryNameCollision() {
        DefaultListableBeanFactory registry = new DefaultListableBeanFactory();
        registry.registerBeanDefinition("schemaRegistry", new RootBeanDefinition(Object.class));

        assertThrows(BeanDefinitionStoreException.class,
                     () -> new SchemaSerializerConfiguration().registerBeanDefinitions(
                             AnnotationMetadata.introspect(XmlSchemaApplication.class), registry));
    }

    @Test
    public void rejectsJsonAndYamlSchemaLocations() {
        for (String location : List.of("schemas/device.json", "schemas/device.yml")) {
            StructDefinitionException failure = assertThrows(
                    StructDefinitionException.class, () -> SchemaContext.load(location));
            assertTrue(failure.getMessage().contains("only XML schema definitions are supported"));
        }
    }

    @Test
    public void rejectsImportWithoutEnableSchemaScan() {
        assertThrows(BeanDefinitionStoreException.class,
                     () -> new SchemaSerializerConfiguration().registerBeanDefinitions(
                             AnnotationMetadata.introspect(WithoutAnnotation.class),
                             new DefaultListableBeanFactory()));
    }

    private static void assertRoundTrip(SchemaContext schemaContext, String schemaName) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            SchemaSerializer.toByteBuf(schemaContext, schemaName, Map.of("id", 42), buffer);
            assertEquals(Map.of("id", 42), SchemaSerializer.toMap(schemaContext, schemaName, buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableSchemaScan(locations = "schemas/device.xml")
    static class TestApplication {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableSchemaScan(locations = "schemas/device.xml")
    static class XmlSchemaApplication {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableSchemaScan(locations = "schemas/custom.xml")
    static class CustomSchemaApplication {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableSchemaScan(locations = "schemas/types.xml")
    static class CustomTypeApplication {
    }

    static class WithoutAnnotation {
    }
}
