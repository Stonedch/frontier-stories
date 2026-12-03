# Frontier Stories

A space sandbox RPG featuring squad management, space station construction and automation, exploration, and faction warfare.

## Build requirements

- JDK 21

## Running locally

Run the desktop client from the repository root.

**Linux and macOS**

```sh
./gradlew :client:desktop:run
```

**Windows PowerShell**

```powershell
.\gradlew.bat :client:desktop:run
```

## Building a desktop JAR

Run `./gradlew :client:desktop:dist` on Linux and macOS, or `.\gradlew.bat :client:desktop:dist` in Windows PowerShell. The JAR is written to `client/desktop/build/libs/`.

## Contributing

Read the [contribution guidelines](CONTRIBUTING.md) before opening a pull request.

## License

The project’s source code is licensed under the [GNU General Public License v3.0](LICENSE).

Some game assets are distributed under Creative Commons licenses. See the attribution files alongside the assets for specific license terms, author credits, and sources.
