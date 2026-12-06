# OptiFlow CRM

**Sistema de gestión comercial para establecimientos de óptica**  
**Proyecto final del Ciclo Formativo de Grado Superior en Desarrollo de Aplicaciones Multiplataforma (DAM)**

**Autor:** Carlos Horrillo · **Entrega parcial:** 20/11/2026 · **Entrega final prevista:** 07/12/2026  
**Repositorio:** https://github.com/CarlosSensei/TFG-Prometeo  
**Estado:** desarrollo funcional finalizado y validado localmente; documentación de entrega en preparación.

## Descripción

**OptiFlow** es un CRM orientado a las operaciones comerciales de una óptica. Centraliza clientes, presupuestos, pedidos, artículos de inventario y seguimientos, con autenticación por roles, notificaciones internas y un panel de indicadores.

La aplicación cubre el ciclo **cliente → presupuesto → pedido → gestión de existencias y seguimiento**. Se concibe como una primera etapa hacia un ERP especializado para ópticas, pero **el ERP completo no forma parte del alcance de este TFG**.

## Funcionalidades implementadas

| Área | Funciones principales |
| --- | --- |
| Autenticación | Inicio y cierre de sesión; JWT y rutas protegidas. |
| Clientes | Alta, edición, búsqueda, filtros, baja lógica y reactivación conservando el historial. |
| Presupuestos | Líneas de artículos, importes, descuentos e impuestos; borradores y transiciones de estado; anulación. |
| Pedidos | Alta manual, conversión desde presupuesto aceptado, consulta de detalle, estados, entrega y cancelación. |
| Inventario | Catálogo de artículos, consultas y movimientos de entrada, salida y ajuste; control de existencias. |
| Seguimientos | Programación, modificación, finalización e historial vinculado a presupuestos. |
| Notificaciones | Notificaciones internas asociadas al seguimiento comercial y prevención de duplicados. |
| Dashboard | Indicadores comerciales y calendario de seguimientos. |
| Búsqueda global | Búsqueda conjunta de clientes, presupuestos y pedidos. |
| Interfaz | Angular con componentes reutilizables, formularios validados y diseño adaptable. |

### Reglas de negocio relevantes

- La **baja de clientes es lógica**: los registros históricos permanecen relacionados. Al registrar de nuevo un DNI desactivado se reactiva el cliente existente.
- Los **presupuestos** solo permiten las modificaciones compatibles con su estado. Los importes se calculan a partir de las líneas y sus reglas comerciales.
- La **conversión de presupuesto a pedido** conserva la vinculación al presupuesto de origen.
- La edición de **pedidos existentes es deliberadamente limitada**: se pueden modificar determinados datos administrativos, pero no sustituir libremente sus líneas comerciales ni forzar estados desde el formulario. Los cambios de estado siguen el flujo de negocio.
- El **inventario** registra trazabilidad de movimientos y evita operaciones que produzcan existencias negativas según las reglas implementadas.

## Tecnologías

| Capa | Tecnología |
| --- | --- |
| Frontend | Angular 22, TypeScript, SCSS y RxJS |
| Backend | Java 27, Spring Boot 4.1.1 |
| API y seguridad | REST, Spring Security, JWT y BCrypt |
| Persistencia | Spring Data JPA, Hibernate y H2 |
| Tests backend | JUnit 5, Mockito, Spring Boot Test y MockMvc |
| Tests frontend | Vitest, Angular Testing y HttpTestingController |
| Construcción | Maven, npm y Angular CLI |
| Control de versiones | Git y GitHub |

**Base de datos:** el entorno incluido en este repositorio utiliza **H2**. PostgreSQL es una posible opción futura de despliegue, **no una dependencia necesaria ni una característica ya implantada en esta entrega**.

## Arquitectura

OptiFlow sigue un **monolito modular**: Spring Boot reúne módulos de negocio separados por funcionalidad (*package by feature*), mientras Angular consume la API mediante servicios HTTP.

```text
TFG-Prometeo/
├── BackEnd Spring Boot/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/optiflow/crm/
│       ├── main/resources/
│       └── test/
├── frontend/
│   ├── angular.json
│   ├── proxy.conf.json
│   ├── package.json
│   └── src/app/
└── README.md
```

Módulos principales del backend:

```text
com.optiflow.crm/
├── auth/
├── client/
├── dashboard/
├── followup/
├── inventory/
│   └── movement/
├── notification/
├── order/
├── quote/
├── search/
├── shared/
└── user/
```

El modelo persistente incluye las entidades `Client`, `User`, `Quote`, `QuoteItem`, `Order`, `OrderItem`, `InventoryItem`, `StockMovement`, `FollowUp` y `Notification`. Las asociaciones y restricciones se desarrollan en la memoria técnica del TFG.

## Instalación y ejecución local

### Requisitos

- **JDK 27**, según `BackEnd Spring Boot/pom.xml`.
- **Maven** disponible en la terminal.
- **Node.js y npm** compatibles con Angular 22. El proyecto declara `npm@11.13.0` en `frontend/package.json`.
- Puertos locales **8080** (backend) y **4200** (frontend) disponibles.

No es necesario instalar PostgreSQL ni disponer de una cuenta en un servicio cloud para ejecutar la versión local.

### 1. Clonar el repositorio

```bash
git clone https://github.com/CarlosSensei/TFG-Prometeo.git
cd TFG-Prometeo
```

### 2. Ejecutar el backend

En una primera terminal, **desde la raíz del repositorio**:

```bash
cd "BackEnd Spring Boot"
mvn clean verify
mvn spring-boot:run
```

El servidor escucha en **http://127.0.0.1:8080**. La base H2 de desarrollo se configura en `./data/optiflow`, con ruta relativa a la carpeta desde la que se inicia el backend.

> **Importante: reinicio de datos.** La configuración actual contiene `spring.jpa.hibernate.ddl-auto=create` y `spring.sql.init.mode=always`. Por ello, **cada arranque recrea el esquema y carga `data.sql`**, descartando cambios anteriores. Utiliza únicamente datos de desarrollo y haz una copia de la base si necesitas conservar una sesión de pruebas. Esta configuración **no debe utilizarse en producción**.

### 3. Ejecutar el frontend

En una **segunda terminal**, desde la raíz del repositorio:

```bash
cd frontend
npm ci
npm start
```

Abre **http://localhost:4200**.

La configuración `frontend/proxy.conf.json` envía las peticiones de Angular bajo `/api` al backend en `http://127.0.0.1:8080`, eliminando el prefijo `/api`. **Inicia también Spring Boot**: ejecutar solo Angular no permite consultar ni modificar los datos comerciales.

### Datos iniciales y acceso

`BackEnd Spring Boot/src/main/resources/data.sql` contiene datos locales de desarrollo. Revisa las cuentas y contraseñas de ese archivo antes de probar el login; los valores sembrados pueden diferir de una base previamente modificada. **No se publican credenciales en este README.**

> **Aviso de seguridad:** `application.properties` incorpora una clave JWT de respaldo para desarrollo y habilita la consola H2. Antes de exponer la API en Internet deben configurarse secretos seguros, restringirse el acceso y revisarse las opciones de inicialización de base de datos. **La configuración actual está orientada a uso local.**

## Pruebas y validación

### Pruebas automatizadas

**Backend**:

```bash
cd "BackEnd Spring Boot"
mvn clean verify
```

**Frontend**:

```bash
cd frontend
npm test -- --watch=false
npm run build
```

En la **validación local de cierre** se comunicaron resultados satisfactorios para `mvn clean verify` y para una suite frontend ampliada a **57 tests**. Esas cifras reflejan las ejecuciones locales realizadas durante el TFG; **no equivalen a una ejecución CI ni garantizan que todos los archivos añadidos localmente estén sincronizados en la rama remota**. Para reproducir la evidencia, ejecuta las instrucciones anteriores en el estado de código entregado.

La estrategia incluye pruebas unitarias, de integración y de controladores, entre otras, sobre:

- Seguridad, tokens JWT, validaciones y permisos.
- Servicios, repositorios y mappers de clientes, presupuestos y pedidos.
- Conversión de presupuestos a pedidos, transacciones y rollback.
- Inventario, movimientos de existencias y concurrencia.
- Seguimientos, eventos, notificaciones y reintentos.
- Dashboard, búsqueda global y componentes/servicios HTTP de Angular.

### Pruebas funcionales manuales

Se validaron manualmente **36 recorridos funcionales de 36** en el entorno local, correspondientes a autenticación, clientes, presupuestos, pedidos, inventario, seguimientos, dashboard, búsqueda y experiencia de usuario.

| Área | Casos validados |
| --- | ---: |
| Autenticación | 4/4 |
| Clientes | 6/6 |
| Presupuestos | 6/6 |
| Pedidos | 6/6 |
| Inventario | 5/5 |
| Seguimientos | 4/4 |
| Dashboard y búsqueda | 3/3 |
| UX y robustez | 2/2 |
| **Total** | **36/36** |

La limitación de edición de pedidos se revisó y aceptó como **restricción funcional prevista**; la reactivación de clientes se comprobó con su historial intacto. Los recorridos se ejecutaron manualmente: **no se presenta esta evidencia como una suite E2E automatizada con Playwright**.

## Diseño e interfaz

El frontend dispone de un sistema de componentes reutilizables en `frontend/src/app/shared/ui/`, independiente de las pantallas funcionales. Las vistas incluyen dashboard, clientes, presupuestos, pedidos, inventario, seguimientos, notificaciones y configuración.

Las **capturas reales y diagramas** se recopilan en la memoria académica. No se incluyen aquí enlaces a imágenes que todavía no estén añadidas al repositorio.

## Alcance, limitaciones y evolución

La entrega cubre el **CRM comercial para ópticas**, no un sistema integral de facturación, gestión clínica o ERP completo.

Quedan planteados como posibles evolutivos:

- Historial de graduaciones y prescripciones, con requisitos adicionales de protección de datos.
- Agenda y gestión de citas.
- Compras, proveedores y gestión multitienda.
- Facturación e integraciones con otras aplicaciones.
- Analítica comercial avanzada y automatizaciones adicionales.
- Despliegue remoto protegido y pruebas E2E automatizadas con Playwright.

Estas ampliaciones **no forman parte de la validación funcional declarada para esta entrega**.

## Documentación académica

El proyecto se acompaña de una **memoria de TFG** con introducción, objetivos, análisis de requisitos, trazabilidad R–F–T–P, casos de uso, modelo E/R, diseño de clases, implementación, planificación, pruebas y conclusiones.

La memoria se entrega como documento académico independiente; no se enlaza un PDF dentro del repositorio hasta que ese archivo esté efectivamente incorporado.

---

**OptiFlow CRM · Carlos Horrillo · CFGS Desarrollo de Aplicaciones Multiplataforma · 2026**
