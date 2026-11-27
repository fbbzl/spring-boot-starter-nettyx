# Spring Boot Starter NettyX

Registers NettyX struct and schema serialization contexts as Spring beans.

```java
@EnableStructScan(scanBasePackages = "org.nettyx.test")
@EnableSchemaScan(locations = {
        "nettyx/device.json",
        "nettyx/geo.yml",
        "nettyx/message.xml"
})
@SpringBootApplication
public class NettyxDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(NettyxDemoApplication.class, args);
    }

}
```

`@EnableStructScan` registers a `StructContext` bean. `@EnableSchemaScan` registers a
`SchemaContext` bean and accepts JSON, YAML/YML, and XML schema locations supported by
NettyX. Locations may be classpath resources, `classpath:` prefixed resources, or file paths.

## Schema usage

Place the schema files under `src/main/resources/nettyx`.

`device.json`:

```json
{
  "namespace": "device",
  "structs": [
    {
      "name": "Device",
      "fields": [
        { "name": "id", "type": "CInt" }
      ]
    }
  ]
}
```

`geo.yml`:

```yaml
namespace: geo
structs:
  - name: GpsPoint
    fields:
      - name: latitude
        type: CDouble
      - name: longitude
        type: CDouble
```

`message.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<structs namespace="message">
    <struct name="Message">
        <field name="code" type="CInt"/>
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
