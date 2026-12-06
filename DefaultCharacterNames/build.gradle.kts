plugins {
    id("starsector-mod")
}

starsectorMod {
    // LunaLib is optional at runtime; it's needed only to compile LunaReader.
    compileAgainst("lunalib")
}
