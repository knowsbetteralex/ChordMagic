# ChordMagic

[Latest laboratory APK / Последняя тестовая APK](https://github.com/knowsbetteralex/ChordMagic/releases/tag/v0.1.1)

Offline Android guitar fingering laboratory. Java, CameraX, MediaPipe Hand Landmarker. No cloud inference.

## Quick start / Быстрый старт

1. Allow camera access / Разрешите камеру. Rear/Front switches cameras; ML toggle isolates inference / Кнопки переключают камеру и распознавание. Диагностика позволяет скопировать ошибки.
2. Frame four consecutive fret spaces, with both outer strings visible / Покажите четыре соседних лада и крайние струны.
3. Freeze and tap Grid / Стоп-кадр → Сетка. Tap four intersections in order: low E at the nut-side boundary, low E at bridge-side boundary four frets away, high E at the same bridge-side boundary, high E at the first boundary. / 6-я струна у начала участка, 6-я у конца, 1-я у конца, 1-я у начала. Выбирайте именно пересечения струн и металлических порожков.
4. Set the first fret number with +/− / Выставьте номер первого лада. If the camera moves, recalibrate / При движении камеры повторите калибровку.
5. Resume or keep the frozen frame; tap Use tips / Пальцы. Yellow rings show proposed contacts, not confirmed pressure.
6. Tap string buttons to correct ? (unknown), x (muted), 0 (open), or fret 1–24. / Уточните каждую струну.
7. Pick a chord and Add / Выберите вариант и добавьте в последовательность. Sequence and fingering are stored locally; Copy exports names.

## Limitations / Ограничения

First lab build: manual four-point grid, standard tuning, approximate fingertip projection, no confirmed barre or mute detection, no automatic fret localization. Chord scores are ranking heuristics, not probabilities. Unknown strings are tested as open or muted, not arbitrary hidden fretted notes. CameraX PreviewView renders independently of the recognition process. ML uses scaled snapshots of the visible preview. Use Rear/Front to switch cameras, ML ON/OFF to isolate recognition, and Diagnostics to copy errors. Switching camera resets calibration. No microphone yet. No phone-side test performed.

Первая лабораторная версия: ручная сетка, стандартный строй, приблизительное сопоставление кончиков пальцев, без достоверного определения баррэ/глушения. Баллы — эвристика, не проценты. Неизвестные струны перебираются как открытые/заглушённые. Микрофон и метроном пока не реализованы.

## Build

JDK 17, Android SDK 35, Gradle 8.9: `gradle :app:testDebugUnitTest :app:assembleDebug`. The build fetches the pinned Google hand model (float16/1); inference is offline. CI uploads a debug-signed APK. For release builds, configure a persistent signing key.

## Roadmap

Automatic string/fret detection; robust temporal tracking and barre; microphone pitch evidence with octave-aware hypotheses and fret-range ranking; metronome and beat-aligned chord changes; projects and MIDI/ChordPro export.
