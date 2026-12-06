# Fret Pro

Fret Pro shows scales, chords and chord voicings on a guitar neck, and helps a player practice the harmony of a song.

## Language

**Song project**:
A song that the player builds or loads, made of an ordered list of **Sections**.
_Avoid_: Project (alone), song file

**Section**:
A named part of a **Song project**, such as Intro or Verse. It holds a saved scale, saved chords and a **Scale roadmap**.
_Avoid_: Part, block

**Passage**:
One step of a **Scale roadmap**: a chord and the scale to play over it.
_Avoid_: Step, bar

**Scale roadmap**:
The ordered list of **Passages** in one **Section**.
_Avoid_: Progression

**Training roadmap**:
All **Passages** of a **Song project**, in song order, that the player steps through. After the last **Passage**, it wraps to the first.
_Avoid_: Playlist, sequence

**Board session**:
What the neck shows now (root, scale or chord, picked notes, chosen voicing) together with the **Song project** position that put it there.
_Avoid_: Board, app state, practice session
