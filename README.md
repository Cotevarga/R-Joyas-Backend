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

La API escucha en `http://localhost:8080`. En el arranque, el catálogo se importa desde `docs/Catálogo_2026.xlsx` cuando la base de datos aún no contiene productos. Las imágenes se sirven desde `Fotos/` bajo `/uploads/fotos/**`. Ambas rutas son relativas al directorio del backend y pueden reemplazarse con `APP_DOCS_DIR` y `APP_FOTOS_DIR`.

## Configuración

Las variables están documentadas en `.env.example`. Configure credenciales reales solo en el entorno de despliegue; no agregue `.env` al repositorio. `SPRING_DATASOURCE_*` permite seleccionar la base de datos. Para producción, use una base persistente (por ejemplo, MariaDB) y un `JWT_SECRET` y `PAYMENT_SETTINGS_ENCRYPTION_KEY` únicos.

### Render y Vercel

En Render configure `FRONTEND_URL` como lista separada por comas, por ejemplo `https://r-joyas-frontend.vercel.app,https://*.vercel.app`. También configure `APP_FRONTEND_BASE_URL=https://r-joyas-frontend.vercel.app`; esta variable debe ser una sola URL y se usa para el retorno de Flow. La política CORS acepta además `http://localhost:5173` y `http://127.0.0.1:5173`.

Las imágenes subidas se guardan en Cloudinary cuando están configuradas juntas `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` y `CLOUDINARY_API_SECRET`; el backend persiste la `secure_url`. Sin esas tres variables, el almacenamiento usa `APP_FOTOS_DIR` local, que no es persistente en el disco efímero de Render.

Las formas de pago se publican según disponibilidad: Flow usa su configuración existente; Webpay requiere `TRANSBANK_COMMERCE_CODE` y `TRANSBANK_API_KEY`; Mercado Pago requiere `MERCADOPAGO_ACCESS_TOKEN` y `MERCADOPAGO_WEBHOOK_SECRET`. `*_ENVIRONMENT` selecciona sandbox/pruebas (`SANDBOX` para Flow, `TEST` para Transbank y Mercado Pago) o producción según el proveedor. La transferencia manual se habilita al guardar los datos bancarios desde el panel de pagos y debe confirmarse por una persona administradora.

## Docker / Render / Railway

El `Dockerfile` compila y ejecuta la aplicación con Java 21. Construya desde la raíz de este repositorio:

```powershell
docker build -t r-joyas-backend .
docker run --env-file .env -p 8080:8080 -v rjoyas-data:/app/data r-joyas-backend
```

Configure un volumen persistente para `/app/data` si usa H2. En Render o Railway, configure las mismas variables como secretos/variables del servicio y use el puerto `8080`. Para una instalación de producción, se recomienda una base de datos gestionada.
