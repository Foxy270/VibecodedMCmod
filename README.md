# Parallel Script (Fabric 1.20.1)

## Сборка
Нужны JDK 17 и Gradle 8.5+:
    gradle build
Готовый мод: build/libs/parallel-script-1.0.0.jar -> в папку mods (нужны Fabric Loader и Fabric API).

## Монстры
watcher (картинка 1) - стоит вдали, исчезает, если смотреть на него ~2,5 сек или подойти ближе 8 блоков.
stalker (картинка 2) - замирает, пока на него смотрят, иначе идёт к игроку.
chaser  (картинка 3) - преследует и бьёт, накладывает тьму.

Свои PNG: src/main/resources/assets/parallelscript/textures/entity/<имя>.png,
имя добавить в VARIANTS (ParallelEntity.java), размер спрайта - метод size() в ParallelRenderer.java.

## Главное событие
Сообщение "Ты здесь не один" -> шаги сзади поверх тяжёлого дыхания -> появляется монстр:
40% watcher за спиной у стены/дерева, 30% stalker и 30% chaser вдали (45-60 блоков).
Первое через 5 минут после входа, дальше раз в 10-20 минут.
Тайминги - константы в начале ScareDirector.java.

## Команды (op)
/parallel notalone      - запустить главное событие
/parallel spawn <вид>   - заспавнить существо перед собой
/parallel scare         - случайное мелкое событие
