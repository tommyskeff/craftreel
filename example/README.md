# craftreel example

A minimal plugin demonstrating craftreel recording and playback on Spigot or
Paper 1.8.8 and Paper 26.3.

## Commands

| Command               | Description                                                           |
|-----------------------|-----------------------------------------------------------------------|
| `/reelrecord [name]`  | Toggle recording the 4x4 chunk area around you to `<name>.reel`.      |
| `/reelplay [name]`    | Toggle a replay of `<name>.reel` for yourself.                        |
| `/reellive [delay]`   | Toggle recording yourself into a live replay with a fixed delay.      |
| `/reelwatch [player]` | Join or leave a running live replay.                                  |

`name` defaults to `demo`. Recordings are saved in the plugin's data folder.

## Building

From the repository root:

```sh
./gradlew :craftreel-example:build
```

This builds two jars in `example/build/libs/`: `craftreel-example-1.8.jar` for a
1.8.8 server (Java 17) and `craftreel-example-26.3.jar` for a Paper 26.3 server
(Java 25). Install the one for your server together with the packetevents
2.14.0 plugin.
