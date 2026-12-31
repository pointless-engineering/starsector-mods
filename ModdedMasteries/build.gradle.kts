plugins {
    id("starsector-mod")
}

starsectorMod {
    // Ship Mastery System is a hard dependency: the preset checks implement its interface.
    compileAgainst("shipmasterysystem")
}
