plugins {
    id("starsector-mod")
}

starsectorMod {
    // Ship Mastery System is a hard dependency: the preset check implements its interface
    // through the Modded Masteries core's base class.
    compileAgainst("shipmasterysystem", "pleng_modded_masteries")
}
