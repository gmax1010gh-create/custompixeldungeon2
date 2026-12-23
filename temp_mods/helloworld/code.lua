-- Hello World Mod
-- Demonstrates basic mod lifecycle hooks and HUD notifications.

function onLoad()
    spd.log("INFO", "Hello World mod initialized!")
    return true
end

function onGameStart(ctx)
    spd.glogPositive("Hello World mod is active!")
    return true
end

function onHeroLevelUp(ctx)
    local level = (ctx and ctx.level) or spd.getHeroLevel()
    spd.glogPositive("Hello World: Reached level " .. tostring(level) .. "!")
    spd.healHero(2)
    return true
end

return true
