# MHGU Database ES - Fork Mejorado
=======================

Este proyecto es un fork de la aplicación original _MHGU Database_ (formalmente MHGen Database).
**Créditos totales a los desarrolladores originales (Gathering Hall Studios)** por la tremenda base de datos y aplicación original.

## Cambios en esta versión (Fork)
- **Modo Oscuro Mejorado**: Colores ajustados para una visualización óptima en la barra lateral con texto azul oscuro.
- **Filtros Avanzados para Armas**: 
  - *Maestro de Espada*: Correcciones y estabilidad en filtros de armas cuerpo a cuerpo.
  - *Artillero*: Filtros avanzados implementados y reparados para Arco (tipos de carga), Ballesta Ligera (disparos rápidos) y Ballesta Pesada (disparo agachado). Se corrigieron diversos "crasheos" (cierres inesperados y bloqueos de la base de datos) al aplicar estos filtros.

---

Source code for the Android app _MHGU Database_.

[<img src="https://f-droid.org/badge/get-it-on.png"
     alt="Get it on F-Droid"
     height="80">](https://f-droid.org/packages/com.ghstudios.android.mhgendatabase/)
[<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png"
     alt="Get it on Google Play"
     height="80">](https://play.google.com/store/apps/details?id=com.ghstudios.android.mhgendatabase)

List of To-Dos can be found on our [Trello Board](https://trello.com/b/tI4PYsgH/mhgen-database)

Join our team on [Slack](gatheringhallstudios.slack.com). Request a slack invitation via <jayson.p.delacruz@gmail.com>

You can also freely join our [Discord](https://discord.gg/k5rmEWh).

### Building
Source runs in Android Studio. Open it, compile it, and run the project. You may need to create an emulator using the AVD Manager.

### Database
Located in `MHGenDatabase\app\src\main\assets\databases`.

### Art
Located in `MHGenDatabase\app\src\main\assets\` and `MHGenDatabase\app\src\main\icon-res\drawable`

### Package Layout

`com.ghstudios.android.data`
  - Contains classes to query the database

`com.ghstudios.android.loader`
  - Contains loaders for UI to load data. Being phased out in favor of ViewModels and LiveData.

`com.ghstudios.android.adapter`
  - Pager adapters
  - RecyclerView adapters and adapter delegates
  
 `com.ghstudios.android.ClickListeners`
 - View ClickListener objects used to handle navigation to a different subsystem.

`com.ghstudios.android.features`
  - Contains subpackages, one for each subsystem supported by the app

`com.ghstudios.android.components`
  - Custom Views

`com.ghstudios.android.util`
  - Various general-purpose utilities and extension functions 
