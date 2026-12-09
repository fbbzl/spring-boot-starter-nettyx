# Spring Boot Starter NettyX

Registers NettyX struct and schema serialization contexts as Spring beans.

```java
@EnableStructScan(scanBasePackages = "org.nettyx.test")
@EnableSchemaScan(locations = "nettyx/device.xml")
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

Place the schema files under `src/main/resources/nettyx`.

`device.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<structs namespace="device">
    <struct name="Device">
        <int32_t name="id"/>
    </struct>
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
