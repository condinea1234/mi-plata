# Mi Plata

Mi Plata es una app Android para controlar gastos diarios, ingresos, pagos y cobros pendientes con una interfaz simple y clara.

## Primera version

- Registrar gastos frecuentes.
- Registrar ingresos.
- Cargar pagos pendientes y marcarlos como pagados.
- Cargar cobros pendientes y marcarlos como cobrados.
- Ver resumen de dinero disponible, gastado hoy, ingresos del mes, pagos y cobros pendientes.
- Guardar los datos localmente en el telefono.

## Monetizacion prevista

La app queda preparada para una version gratuita con anuncios y una opcion Premium sin publicidad.

- `BuildConfig.ADS_ENABLED` permite activar anuncios con AdMob.
- En `debug` se usan IDs oficiales de prueba de Google.
- En `release` los anuncios quedan apagados hasta configurar IDs reales de AdMob.
- `BuildConfig.BILLING_ENABLED` permite activar compras internas cuando se integre Google Play Billing.
- La capa `monetization` define el estado Premium y futuras funciones pagas.

Antes de publicar hay que crear la app en AdMob, reemplazar el `APPLICATION_ID`, reemplazar el banner real y activar `ADS_ENABLED` en `release`.

## Tecnologia

- Kotlin
- Jetpack Compose
- Material 3
- Almacenamiento local simple
- Google Mobile Ads SDK
- Arquitectura simple con ViewModel y repositorio
