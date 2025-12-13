-- Hello World Mod
-- Demonstrates basic mod initialization and event hooks

-- Called when the mod is loaded
function onLoad()
    print("Hello World mod loaded!")
    spd.log("INFO", "Hello World mod initialized successfully")
    return true
end

-- Called when the hero levels up
function onHeroLevelUp(level)
    print("Hero leveled up to level " .. tostring(level) .. "!")
    spd.log("INFO", "Hero reached level " .. tostring(level))
    return true
end

-- Called on game start
function onGameStart()
    print("Game started with Hello World mod active!")
    return true
end

-- Return success
return true
