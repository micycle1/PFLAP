<h1 align="center">
  <a href="https://github.com/micycle1/PFLAP">
  <img src="src/main/resources/data/icon.png" alt="PFLAP"/></a><br>
PFLAP
</h1>

<p align="center"><em>Processing Formal Languages & Automata Package</em></p>

---

**PFLAP** is an interactive graphical tool for constructing and simulating finite automata (machine representations of formal languages), and is my attempt to create a [JFLAP](http://www.jflap.org/) alternative with a more intuitive control scheme and a more pleasant aesthetic using the [Processing](https://processing.org/) library as the graphics backend. I do not intend to implement anywhere near the full functionality present in JFLAP (features such as recursively enumerable languages, transforming context-free languages, etc.).

## Latest Release

:inbox_tray: [PFLAP v.1.0](https://github.com/micycle1/PFLAP/releases)

## Features
* Create and run finite automatons (DFA, DPA, Mealy and Moore machines)
* _Instantaneous_ and _stepping_ simulation modes
* Export machine to .png
* Undo/Redo
* Save/Load
* Colour-customisation of all graphics

## Screenshot
<h1 align="center">
<img src="/assets/screen.PNG"/>
</h1>

## Tasks
- [ ] Batch input for fast-run mode.
- [ ] State position snapping
- [ ] Implement Turning Machines

## Building & Running

PFLAP is a Maven project targeting Java 17.

```bash
mvn package
java -jar target/PFLAP.jar
```

## Libraries
- `processing` [micycle1/processing-core-4](https://github.com/micycle1/processing-core-4) (Processing core, forked for Java 17)
- `controlP5` [micycle1/controlp5](https://github.com/micycle1/controlp5) (fork, via JitPack)
- `dashedlines` [micycle1/-dashed-lines-for-processing-](https://github.com/micycle1/-dashed-lines-for-processing-) (fork, via JitPack)
- `guava` [github](https://github.com/google/guava)
- `zoompan` [micycle1/gicentreutils](https://github.com/micycle1/gicentreutils) (fork, via JitPack)
