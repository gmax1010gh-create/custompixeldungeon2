-- Endless Mode Mod (100% Free & Open Source)
-- Enables an endless, themeless dungeon with no hero level cap,
-- no boss floors, and continuously scaling floors and enemies.

local lastAnnouncedDepth = -1

local function activateEndlessMode()
    if spd and spd.setEndlessMode then
        spd.setEndlessMode(true, true, true, true, true, true)
        return true
    end
    return false
end

local function formatScale(value)
    local num = tonumber(value) or 1.0
    return string.format("%.2fx", num)
end

local function getScaleSummary()
    local total = 1.0
    local floorScale = 1.0
    local levelScale = 1.0

    if spd and spd.getEndlessScale then
        total = spd.getEndlessScale() or 1.0
    end
    if spd and spd.getEndlessFloorScale then
        floorScale = spd.getEndlessFloorScale() or 1.0
    end
    if spd and spd.getEndlessLevelScale then
        levelScale = spd.getEndlessLevelScale() or 1.0
    end

    return formatScale(total)
        .. " (Floor " .. formatScale(floorScale)
        .. ", Lv " .. formatScale(levelScale) .. ")"
end

function onLoad()
    local active = activateEndlessMode()
    if spd and spd.log then
        if active then
            spd.log("INFO", "Endless Mode v1.0.0 enabled (no theme, no bosses, no level cap).")
        else
            spd.log("WARN", "Endless Mode API unavailable; please update to CustomPD2 v3.0.0+.")
        end
    end
    return true
end

function onGameStart(ctx)
    lastAnnouncedDepth = -1
    activateEndlessMode()
    if spd and spd.glogPositive then
        spd.glogPositive("Endless Mode active: no theme, no bosses, no level cap.")
    end
    return true
end

function onGameLoad(ctx)
    lastAnnouncedDepth = -1
    activateEndlessMode()
    local depth = (ctx and ctx.depth) or (spd and spd.getCurrentDepth and spd.getCurrentDepth()) or 0
    if depth > 0 and spd and spd.glogPositive then
        spd.glogPositive("Endless Mode resumed on Floor " .. tostring(depth) .. " | Scale " .. getScaleSummary())
        lastAnnouncedDepth = depth
    end
    return true
end

function onDepthOrLevelEnter(ctx)
    activateEndlessMode()
    local depth = (ctx and ctx.depth) or (spd and spd.getCurrentDepth and spd.getCurrentDepth()) or 0
    if depth <= 0 or depth == lastAnnouncedDepth then
        return true
    end
    lastAnnouncedDepth = depth

    if spd and spd.glog then
        spd.glog("Endless Floor " .. tostring(depth) .. " | Scale: " .. getScaleSummary())
    end
    return true
end

function onHeroLevelUp(ctx)
    local level = (ctx and ctx.level) or (spd and spd.getHeroLevel and spd.getHeroLevel()) or 0
    if level > 30 and spd and spd.glogPositive then
        local total = (spd.getEndlessScale and spd.getEndlessScale()) or 1.0
        spd.glogPositive("Endless Level " .. tostring(level) .. "! Enemy Scale: " .. formatScale(total))
    end
    return true
end

return true
