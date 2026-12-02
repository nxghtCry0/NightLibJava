---
description: Package overview and complete class index for dev.nightlib, dev.nightlib.client, dev.nightlib.model, and dev.nightlib.persist.
---

# Core & Model API Reference

This space documents the foundational runtime, application bootstrap, data model, interaction contracts, and JSON persistence layer of NightLib on **Minecraft 26.3** (`~26.3`), **Java 25** (`>=25`), **Fabric Loader `>=0.20.1`**, and **Fabric API `0.166.2+26.3`** (unobfuscated `net.fabricmc.fabric-loom`). Every signature, parameter name, return type, default value, and enum constant matches the Java source verbatim.

## Covered Packages

| Package | Responsibility | Primary Page |
| :--- | :--- | :--- |
| `dev.nightlib` | Fabric mod entrypoint, global app/subsystem registry, and `NightApp` all-in-one application container. | [NightLib & NightApp](nightlib-and-app.md) |
| `dev.nightlib.client` | Fabric client entrypoint, HUD/input mixin dispatch hooks, and the dev-environment showcase app. | [NightLib & NightApp](nightlib-and-app.md) |
| `dev.nightlib.model` | Catalog hierarchy, fluent DSL builders, cards, controls, reactive bindings, custom sections, dashboard snapshots, session telemetry, modals, and geometry helpers. | [Catalog & Builder](catalog-and-builder.md), [Cards & Controls](cards-and-controls.md), [Dashboard & Interaction](dashboard-and-interaction.md) |
| `dev.nightlib.persist` | Stateless snapshot capture/apply engine, JSON file & profile store, and serializable DTO schema. | [Persistence](persistence.md) |

## Complete Class Index

| Type | Kind | Visibility | Package | Reference Page |
| :--- | :--- | :--- | :--- | :--- |
| `NightLib` | `final class` (`ModInitializer`) | `public` | `dev.nightlib` | [NightLib & NightApp](nightlib-and-app.md#nightlib) |
| `NightApp` | `final class` | `public` | `dev.nightlib` | [NightLib & NightApp](nightlib-and-app.md#nightapp) |
| `NightApp.Builder` | `static final class` | `public` | `dev.nightlib` | [NightLib & NightApp](nightlib-and-app.md#nightappbuilder) |
| `NightLibClient` | `final class` (`ClientModInitializer`) | `public` | `dev.nightlib.client` | [NightLib & NightApp](nightlib-and-app.md#nightlibclient) |
| `NightDevShowcase` | `final class` | package-private | `dev.nightlib.client` | [NightLib & NightApp](nightlib-and-app.md#nightdevshowcase) |
| `NightCatalog` | `final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcatalog) |
| `NightCatalog.SearchFilter` | `enum` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcatalogsearchfilter) |
| `NightCatalog.CardToggleListener` | `@FunctionalInterface` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcatalogcardtogglelistener) |
| `NightCatalog.SearchHit` | `record` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcatalogsearchhit) |
| `NightCatalogBuilder` | `final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcatalogbuilder) |
| `NightCatalogBuilder.CategoryBuilder` | `static final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#categorybuilder) |
| `NightCatalogBuilder.TabBuilder` | `static final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#tabbuilder) |
| `NightCatalogBuilder.CardBuilder` | `static final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#cardbuilder) |
| `NightCategory` | `final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightcategory) |
| `NightTab` | `final class` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nighttab) |
| `TabLayoutMode` | `enum` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#tablayoutmode) |
| `NightSection` | `interface` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightsection) |
| `NightSection.MeasureContext` | `record` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightsectionmeasurecontext) |
| `NightSection.RenderContext` | `record` | `public` | `dev.nightlib.model` | [Catalog & Builder](catalog-and-builder.md#nightsectionrendercontext) |
| `NightCard` | `final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcard) |
| `NightChoice` | `final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightchoice) |
| `NightBinding<T>` | `final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightbinding) |
| `NightControl` | `abstract class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrol) |
| `NightControl.Toggle` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontroltoggle) |
| `NightControl.Slider` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolslider) |
| `NightControl.RangeSlider` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolrangeslider) |
| `NightControl.Select` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolselect) |
| `NightControl.Text` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontroltext) |
| `NightControl.ColorPicker` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolcolorpicker) |
| `NightControl.Keybind` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolkeybind) |
| `NightControl.Action` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolaction) |
| `NightControl.Separator` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolseparator) |
| `NightControl.Custom` | `static final class` | `public` | `dev.nightlib.model` | [Cards & Controls](cards-and-controls.md#nightcontrolcustom) |
| `NightDashboardProvider` | `interface` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightdashboardprovider) |
| `NightHeaderAccessory` | `@FunctionalInterface` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightheaderaccessory) |
| `NightSessionTracker` | `final class` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightsessiontracker) |
| `NightSessionTracker.ActivityEntry` | `record` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightsessiontrackeractivityentry) |
| `NightScreenActions` | `interface` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightscreenactions) |
| `NightModal` | `interface` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nightmodal) |
| `NightHitRect` | `record` | `public` | `dev.nightlib.model` | [Dashboard & Interaction](dashboard-and-interaction.md#nighthitrect) |
| `NightStatePersistence` | `final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#nightstatepersistence) |
| `NightConfigStore` | `final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#nightconfigstore) |
| `NightCatalogSnapshot` | `final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#nightcatalogsnapshot) |
| `NightCatalogSnapshot.RangePair` | `static final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#rangepair) |
| `NightCatalogSnapshot.PersistedBind` | `static final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#persistedbind) |
| `NightCatalogSnapshot.HudPlacement` | `static final class` | `public` | `dev.nightlib.persist` | [Persistence](persistence.md#hudplacement) |

## Architecture at a Glance

```text
NightLib (global registry)
 └── NightApp (wired container)
      ├── NightCatalog (indexed model tree)
      │    └── NightCategory
      │         └── NightTab (TabLayoutMode, topSection, customSection)
      │              └── NightCard (NightChoice, quickControl, NightControl[], NightHeaderAccessory)
      │                   └── NightControl.* ──▶ NightBinding<T>
      ├── NightDashboardProvider ──▶ NightSessionTracker
      ├── NightScreenActions ──▶ NightModal / NightSection / NightHitRect
      └── NightConfigStore ──▶ NightStatePersistence ──▶ NightCatalogSnapshot (JSON)
```

{% hint style="info" %}
**License & Modification Policy (`src/main/java/dev/nightlib/README.txt`)**  
NightLib is licensed **All Rights Reserved**. Direct modifications to the UI library cannot be shared, distributed, or published without explicit permission from the copyright holder. Closed-source projects may make private internal adjustments for their own use, provided those private changes are never redistributed. Feature requests and contributions should be submitted via the project's GitHub issue tracker.
{% endhint %}
