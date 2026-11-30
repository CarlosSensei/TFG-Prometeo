# OptiFlow CRM

### Sistema de gestión comercial para establecimientos de óptica

**Trabajo de Fin de Grado Superior — Desarrollo de Aplicaciones Multiplataforma (DAM)**

**Autor:** Carlos Horrillo  
**Proyecto:** OptiFlow CRM  
**Repositorio:** [TFG-Prometeo](https://github.com/CarlosSensei/TFG-Prometeo)  
**Estado:** Desarrollo y validación

---

## 1. Descripción del proyecto

**OptiFlow** es una aplicación de gestión de relaciones con clientes (CRM) diseñada específicamente para establecimientos del sector óptico.

El proyecto nace de la necesidad de digitalizar y centralizar determinados procesos comerciales que habitualmente se gestionan mediante herramientas independientes, procedimientos manuales o sistemas con escasa integración.

OptiFlow permite administrar información de clientes, gestionar presupuestos y pedidos, consultar el inventario y automatizar determinadas tareas de seguimiento comercial.

La aplicación se desarrolla utilizando **Java y Spring Boot para el backend y Angular para el frontend**, con una arquitectura orientada a la modularidad, la mantenibilidad y la evolución del producto.

Aunque el alcance inicial corresponde a un CRM, OptiFlow se concibe como la primera fase de una plataforma más ambiciosa: un futuro ERP especializado en ópticas, capaz de integrar operaciones comerciales, inventario, procesos internos y nuevas automatizaciones.

## 2. Motivación

La transformación digital del comercio minorista requiere soluciones que faciliten el trabajo diario y mejoren la experiencia del cliente.

En establecimientos ópticos, buena parte de la actividad comercial gira alrededor de procesos conectados: atención al cliente, preparación de presupuestos, seguimiento de propuestas, formalización de pedidos y entrega de productos.

Cuando estas operaciones no están correctamente integradas, pueden producirse duplicidades, pérdidas de información, retrasos y dificultades para realizar un seguimiento comercial efectivo.

OptiFlow pretende ofrecer una solución centralizada, accesible e intuitiva que facilite la gestión comercial y permita evolucionar hacia una mayor automatización.

El proyecto combina conocimientos de desarrollo de software con una visión práctica de los procesos de negocio y la gestión del retail.

## 3. Objetivos

### Objetivo general

Diseñar y desarrollar una aplicación CRM funcional para ópticas que centralice la información comercial y simplifique los principales procesos de gestión de clientes, presupuestos, pedidos y seguimientos.

### Objetivos específicos

- Desarrollar una API REST utilizando Java y Spring Boot.
- Implementar un frontend moderno con Angular.
- Gestionar clientes y sus datos de contacto.
- Crear y administrar presupuestos comerciales.
- Convertir presupuestos aceptados en pedidos.
- Gestionar artículos y existencias del inventario.
- Programar seguimientos comerciales y generar notificaciones.
- Incorporar autenticación y autorización mediante JWT.
- Aplicar validaciones y reglas de negocio.
- Implementar pruebas unitarias y de integración.
- Diseñar una arquitectura modular que facilite futuras ampliaciones.

## 4. Funcionalidades

### Gestión de clientes

Permite centralizar la información necesaria para la relación comercial con los clientes.

Incluye operaciones de alta, consulta, modificación, búsqueda y desactivación lógica de registros.

### Gestión de presupuestos

Los usuarios pueden crear propuestas comerciales y asociarlas a clientes y artículos del inventario.

El sistema contempla diferentes estados del presupuesto y gestiona los importes económicos, descuentos e impuestos.

### Gestión de pedidos

Los presupuestos aceptados pueden convertirse en pedidos, conservando la referencia al documento de origen y los datos comerciales correspondientes.

El sistema contempla diferentes estados para representar el ciclo de vida de cada pedido.

### Gestión de inventario

Permite registrar y consultar artículos, diferenciarlos por categoría y almacenar información comercial como precio, impuestos y existencias.

### Seguimientos comerciales

El módulo de seguimiento permite programar actuaciones relacionadas con presupuestos y clientes.

Un proceso programado identifica seguimientos vencidos y genera eventos que pueden producir notificaciones internas.

### Notificaciones

Las notificaciones informan de acontecimientos relevantes relacionados con los procesos comerciales.

El sistema incorpora mecanismos para evitar duplicados y controlar el procesamiento de eventos.

### Gestión de usuarios y seguridad

El backend utiliza autenticación mediante JWT y un sistema de autorización basado en roles.

Se contemplan los perfiles:

- `ADMIN`: administrador.
- `DIRECTOR`: dirección.
- `OPTICIAN`: óptico.
- `SELLER`: vendedor.

Los permisos concretos dependen de la configuración de seguridad de cada endpoint.

## 5. Tecnologías utilizadas

| Área | Tecnología |
|---|---|
| Lenguaje backend | Java |
| Framework backend | Spring Boot |
| API | REST |
| Seguridad | Spring Security + JWT |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos de desarrollo | H2 |
| Base de datos prevista para despliegue | PostgreSQL |
| Frontend | Angular + TypeScript |
| Gestión de dependencias | Maven |
| Testing | JUnit, Mockito y Spring Boot Test |
| Control de versiones | Git + GitHub |
| Entorno de desarrollo | IntelliJ IDEA y Visual Studio Code |

## 6. Arquitectura

OptiFlow utiliza una **arquitectura de monolito modular**, organizada por funcionalidades de negocio.

Este enfoque permite separar las responsabilidades de cada módulo sin introducir la complejidad operativa de una arquitectura de microservicios.

El backend sigue una organización *package by feature*, agrupando los elementos relacionados con una misma funcionalidad.

### Estructura general

```text
TFG-Prometeo/
├── BackEnd/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/optiflow/crm/
│   │   │   └── resources/
│   │   └── test/
│   └── pom.xml
│
├── FrontEnd/
│   └── Aplicación Angular
│
└── README.md
```

*Los nombres exactos de las carpetas deberán ajustarse a la estructura definitiva del repositorio.*

### Módulos principales del backend

```text
com.optiflow.crm
├── auth
├── client
├── followup
├── inventory
├── notification
├── order
├── quote
└── user
```

### Flujo funcional principal

```text
CLIENTE
   │
   ▼
PRESUPUESTO
   │
   ├── Borrador
   ├── Enviado
   ├── Aceptado
   ├── Rechazado
   └── Expirado
   │
   ▼
CONVERSIÓN A PEDIDO
   │
   ▼
GESTIÓN DEL PEDIDO
   │
   ▼
ENTREGA
```

De forma complementaria, los presupuestos pueden tener seguimientos programados que alimentan el sistema de notificaciones.

## 7. Instalación y ejecución

### Requisitos previos

Para ejecutar el proyecto en un entorno local se necesita:

- JDK compatible con la versión de Spring Boot configurada.
- Maven.
- Node.js y npm para el frontend.
- Un IDE compatible con Java y TypeScript.

### 7.1. Clonar el repositorio

```bash
git clone https://github.com/CarlosSensei/TFG-Prometeo.git

cd TFG-Prometeo
```

### 7.2. Ejecutar el backend

Acceder a la carpeta del backend:

```bash
cd BackEnd
```

Instalar dependencias y ejecutar las pruebas:

```bash
mvn clean verify
```

Iniciar Spring Boot:

```bash
mvn spring-boot:run
```

Por defecto, la API se ejecuta en:

```text
http://localhost:8080
```

La configuración de desarrollo utiliza H2 como base de datos.

### 7.3. Ejecutar el frontend

Acceder a la carpeta del frontend:

```bash
cd FrontEnd
```

Instalar dependencias:

```bash
npm install
```

Iniciar Angular:

```bash
npm start
```

La dirección habitual del servidor de desarrollo es:

```text
http://localhost:4200
```

*Los comandos y rutas se verificarán con los archivos de configuración definitivos de cada aplicación.*

## 8. Datos de demostración

El proyecto dispone de un archivo `data.sql` para cargar datos de ejemplo en el entorno de desarrollo.

Incluye registros representativos de diferentes operaciones comerciales:

- Usuarios y roles.
- Clientes.
- Artículos del inventario.
- Presupuestos en diferentes estados.
- Pedidos.
- Seguimientos y notificaciones.

Estos datos permiten validar el funcionamiento de los módulos y realizar una demostración de los flujos de negocio.

Los usuarios, contraseñas y mecanismos de acceso utilizados en entornos de demostración deben mantenerse separados de los entornos de producción.

## 9. Seguridad

La aplicación incorpora mecanismos de seguridad implementados mediante Spring Security.

Entre sus características destacan:

- Autenticación mediante credenciales.
- Generación y validación de tokens JWT.
- Autorización basada en roles.
- Contraseñas almacenadas mediante hash BCrypt.
- Sesiones sin estado en la API.
- Configuración de CORS.
- Restricciones de acceso a endpoints.
- Validación de los datos recibidos.

El objetivo es proteger las operaciones comerciales y establecer una base de seguridad adecuada para futuras ampliaciones.

## 10. Pruebas y calidad del software

La validación del backend es una parte fundamental del proyecto.

Se han desarrollado pruebas unitarias y de integración para comprobar funcionalidades y reglas de negocio.

### Áreas verificadas

| Módulo | Pruebas |
|---|---|
| Clientes | Validaciones, servicios y operaciones CRUD |
| Presupuestos | Estados, cálculos y operaciones |
| Pedidos | Conversión desde presupuestos |
| Seguridad | Autenticación, JWT y permisos |
| Inventario | Consultas y filtros |
| Seguimientos | Procesamiento de seguimientos vencidos |
| Notificaciones | Generación y prevención de duplicados |
| Transacciones | Rollback y recuperación ante errores |

Una de las pruebas relevantes del proyecto verifica que un fallo durante la creación de una notificación puede revertir la operación transaccional, permitiendo un nuevo intento sin duplicar el resultado.

### Ejecución de pruebas

```bash
mvn clean verify
```

La ejecución global y sus métricas se documentarán una vez completada la validación final.

## 11. Experiencia de usuario

El frontend se plantea con una interfaz moderna, clara y orientada al trabajo diario de los empleados de una óptica.

Los criterios de diseño incluyen:

- Navegación sencilla entre módulos.
- Acceso rápido a operaciones frecuentes.
- Formularios con validaciones comprensibles.
- Información comercial organizada.
- Diseño adaptable a diferentes resoluciones.
- Consistencia visual mediante un sistema de diseño.
- Atención a la accesibilidad y facilidad de uso.

El objetivo es reducir la fricción operativa y facilitar el acceso a la información relevante.

## 12. Evolución futura

OptiFlow está concebido como un producto ampliable.

Entre las posibles funcionalidades futuras se encuentran:

- Historial de graduaciones y prescripciones ópticas.
- Fichas técnicas de lentes y monturas.
- Gestión de citas y agenda.
- Control avanzado de inventario.
- Gestión de proveedores y compras.
- Automatización de comunicaciones comerciales.
- Paneles analíticos de ventas y resultados.
- Integración con herramientas de facturación.
- Gestión de múltiples establecimientos.
- Incorporación de funcionalidades de inteligencia artificial.

Estas propuestas quedan fuera del alcance inicial del TFG y representan líneas de evolución hacia un ERP especializado para ópticas.

## 13. Documentación y capturas

Se incorporarán capturas representativas de las principales pantallas de la aplicación:

- Autenticación.
- Dashboard.
- Listado y ficha de clientes.
- Gestión de presupuestos.
- Conversión a pedido.
- Gestión de pedidos.
- Inventario.
- Seguimientos y notificaciones.

También se añadirá la documentación técnica necesaria para explicar las decisiones de arquitectura, el modelo de datos y las principales reglas de negocio.

## 14. Conclusiones

OptiFlow permite aplicar de forma práctica conocimientos de programación orientada a objetos, desarrollo backend, diseño de APIs REST, persistencia de datos, seguridad, pruebas de software y desarrollo frontend.

El proyecto también plantea un reto de análisis funcional, al trasladar procesos comerciales reales a un sistema informático modular.

Más allá de su valor académico, OptiFlow constituye una base tecnológica para explorar el desarrollo de herramientas de gestión especializadas en el sector óptico.

---

**OptiFlow CRM — Trabajo de Fin de Grado Superior en Desarrollo de Aplicaciones Multiplataforma**

Desarrollado por Carlos Horrillo.
