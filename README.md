# R Joyas de Plata — Backend

API REST de Spring Boot para catálogo, autenticación, pedidos, pagos y administración.

## Requisitos y ejecución local

- Java 21
- Maven 3.9+

Desde esta carpeta:

```powershell
Copy-Item .env.example .env
mvn test
mvn spring-boot:run
```

La API escucha en `http://localhost:8080`. En el arranque, si la base de datos no contiene productos, el catálogo inicial se importa desde `docs/Catálogo_2026.xlsx`. Luego, los productos de `docs/Maestro_Productos.xlsx` que aún no existan por SKU se agregan sin modificar los registros existentes. Para esos productos, `docs/Joyas.xlsx` aporta el costo y peso promedio de las filas con el mismo nombre, el precio de `Precio Venta` y el stock contado desde las filas con estado `Disponible`; quedan `Activo` si tienen stock y `Agotado` si no. Las imágenes se sirven desde `Fotos/` bajo `/uploads/fotos/**`. Estas rutas son relativas al directorio del backend y pueden reemplazarse con `APP_DOCS_DIR` y `APP_FOTOS_DIR`.

## Configuración

Las variables están documentadas en `.env.example`. Configure credenciales reales solo en el entorno de despliegue; no agregue `.env` al repositorio. `SPRING_DATASOURCE_*` permite seleccionar la base de datos. Para producción, use una base persistente (por ejemplo, MariaDB) y un `JWT_SECRET` y `PAYMENT_SETTINGS_ENCRYPTION_KEY` únicos.

### Render y Vercel

En Render configure `FRONTEND_URL` como lista separada por comas, por ejemplo `https://r-joyas-frontend.vercel.app,https://*.vercel.app`. También configure `APP_FRONTEND_BASE_URL=https://r-joyas-frontend.vercel.app`; esta variable debe ser una sola URL y se usa para el retorno de Flow. La política CORS acepta además `http://localhost:5173` y `http://127.0.0.1:5173`.

Las imágenes subidas se guardan en Cloudinary cuando están configuradas juntas `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` y `CLOUDINARY_API_SECRET`; el backend persiste la `secure_url`. El almacenamiento local vía `APP_FOTOS_DIR` se permite en desarrollo. En Render se rechaza automáticamente si faltan las credenciales de Cloudinary; en otras plataformas de producción active el perfil Spring `prod` o defina `APP_REQUIRE_CLOUDINARY=true`.

Las formas de pago se publican según disponibilidad: Flow usa su configuración existente; Webpay requiere `TRANSBANK_COMMERCE_CODE` y `TRANSBANK_API_KEY`; Mercado Pago requiere `MERCADOPAGO_ACCESS_TOKEN` y `MERCADOPAGO_WEBHOOK_SECRET`. `*_ENVIRONMENT` selecciona sandbox/pruebas (`SANDBOX` para Flow, `TEST` para Transbank y Mercado Pago) o producción según el proveedor. La transferencia manual se habilita al guardar los datos bancarios desde el panel de pagos y debe confirmarse por una persona administradora.

## Reservas, POS e inventario

Cada pedido pendiente reserva sus unidades durante 15 minutos. Las reservas vencidas se liberan automáticamente; un pago que llegue tarde se acepta solo si aún hay stock disponible. Si no lo hay, queda como `PAGO_REVISAR` sin descontar unidades, y un administrador puede aprobarlo al reponer stock o registrar la referencia de un reembolso ya realizado. Las ventas desde el POS aceptan efectivo o transferencia y descuentan stock en la misma transacción.

Los cambios por ventas, POS, devoluciones, altas/ediciones y ajustes manuales generan movimientos de inventario. El endpoint de lectura `GET /api/v1/admin/inventory/movements` y el ajuste `PATCH /api/v1/admin/products/{id}/stock` requieren rol administrador. Los costos históricos faltantes permanecen identificados como desconocidos; nunca se reconstruyen con el costo actual.

## Docker / Render / Railway

El `Dockerfile` compila y ejecuta la aplicación con Java 21. Construya desde la raíz de este repositorio:

```powershell
docker build -t r-joyas-backend .
docker run --env-file .env -p 8080:8080 -v rjoyas-data:/app/data r-joyas-backend
```

Configure un volumen persistente para `/app/data` si usa H2. En Render o Railway, configure las mismas variables como secretos/variables del servicio y use el puerto `8080`. Para una instalación de producción, se recomienda una base de datos gestionada.
