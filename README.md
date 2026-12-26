# Spring Boot Starter NettyX

Registers NettyX struct and schema serialization contexts as Spring beans.

## Install

The version combines the NettyX version and the Spring Boot version, separated by an underscore.

```xml
<dependency>
    <groupId>io.github.fbbzl</groupId>
    <artifactId>spring-boot-starter-nettyx</artifactId>
    <version>3.6.0_4.1.3</version>
</dependency>
```

```groovy
implementation 'io.github.fbbzl:spring-boot-starter-nettyx:3.6.0_4.1.3'
```

## Configuration

```java
@EnableStructScan(scanBasePackages = "org.nettyx.test")
@EnableSchemaScan(locations = {
        "nettyx/types.xml",
        "nettyx/device.xml"
})
@SpringBootApplication
public class NettyxDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(NettyxDemoApplication.class, args);
    }

}
```

`@EnableStructScan` registers a `StructContext` bean. `@EnableSchemaScan` registers a
`SchemaContext` bean and accepts XML schema locations supported by NettyX. Locations may be
classpath resources, `classpath:` prefixed resources, or file paths.

## Schema usage

Place the schema files under `src/main/resources/nettyx`. NettyX loads every `<types>`
document before it parses any `<structs>` document, so the locations can be listed in either
order. A schema context keeps these type definitions local to that load.

`types.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<types>
    <uint24_t type="integer" length="3" signed="false"/>
</types>
```

`device.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<structs namespace="device">
    <Device>
        <uint24_t name="id"/>
    </Device>
</structs>
```

Inject the registered `SchemaContext` and use the fully qualified schema name to serialize
and deserialize values:

```java
@Service
public class DeviceSerializer {

    private final SchemaContext schemaContext;

    public DeviceSerializer(SchemaContext schemaContext) {
        this.schemaContext = schemaContext;
    }

    public Map<String, Object> roundTrip(int id) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            SchemaSerializer.toByteBuf(
                    schemaContext,
                    "device.Device",
                    Map.of("id", id),
                    buffer
            );
            return SchemaSerializer.toMap(schemaContext, "device.Device", buffer);
        } finally {
            buffer.release();
        }
    }
}
```
