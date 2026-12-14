"""Ersetzt den repositories-Block in build.gradle durch Mojang + Maven Central (fuer 26.2)."""
p = "mod26/build.gradle"
s = open(p, encoding="utf-8").read()
i = s.index("repositories {")
j = s.index("dependencies {")
new = "repositories {\n    maven { url 'https://libraries.minecraft.net/'; metadataSources { mavenPom(); artifact() } }\n    mavenCentral()\n}\n\n"
open(p, "w", encoding="utf-8").write(s[:i] + new + s[j:])
