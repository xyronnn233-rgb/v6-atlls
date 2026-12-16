# Atalass Client

Один jar с семью модами внутри (jar-in-jar) и меню Atalass. Fabric, Minecraft 1.21.11, Java 21.

## Сборка
1. Установи JDK 21.
2. В папке проекта: `gradlew build` (Windows: `.\gradlew.bat build`).
3. Готовый файл: `build/libs/atalass-client-1.0.0.jar`.
4. Положи его в `mods` вместе с Fabric API.

## Оформление
- Бирюзово-чёрная тема, свечение, плавное открытие, шрифт IBM Plex Sans (лицензия OFL лежит в `assets/atalass_client/font`).
- Цвета и рисование в `Ui.java`, шрифты в `Fonts.java`, общая основа окон в `StyledScreen.java`.
- Окна: меню клиента (`ClickGui`), p5glow (`P5Screen`), KitSort (`KitScreen`), ChunkHelper (`ChunkScreen`).

## Как работает
- Меню открывается только сочетанием `U` + `I` (зашито в код, в настройках не меняется).
- Бинды всех модов назначаются в разделе «Бинды» меню. По умолчанию ни одна не назначена.
- ChunkHelper: бинд «заприватить чанк» приватит чанк под тобой, номер в названии растёт сам.
- Команды модов (`/ghast ...`, `/mm ...`, `/expand` у ChunkHelper) остались как были.
- Новый мод: положи его jar в `src/main/resources/META-INF/jars/`, добавь строку в `"jars"` в `fabric.mod.json`
  и модуль в `Registry.java`.
