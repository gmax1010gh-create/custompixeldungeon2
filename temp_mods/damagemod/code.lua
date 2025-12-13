-- Damage Modifier Mod
-- Demonstrates damage modification and combat hooks

-- Configuration
local DAMAGE_REDUCTION = 0.20  -- 20% damage reduction

-- Called when the mod is loaded
function onLoad()
    print("Damage Modifier mod loaded!")
    spd.log("INFO", "Damage reduction set to " .. (DAMAGE_REDUCTION * 100) .. "%")
    return true
end

-- Called when the hero takes damage
function onHeroTakeDamage(damage, source)
    -- Calculate reduced damage
    local originalDamage = damage
    local reducedDamage = math.floor(damage * (1.0 - DAMAGE_REDUCTION))

    -- Ensure minimum damage of 1
    if reducedDamage < 1 and damage > 0 then
        reducedDamage = 1
    end

    -- Log the reduction
    local reduction = originalDamage - reducedDamage
    if reduction > 0 then
        print("Damage reduced: " .. originalDamage .. " -> " .. reducedDamage .. " (-" .. reduction .. ")")
        spd.log("DEBUG", "Reduced " .. reduction .. " damage from " .. tostring(source))
    end

    -- Return the modified damage value
    return reducedDamage
end

-- Called when the hero deals damage
function onHeroDealDamage(damage, target)
    print("Hero dealt " .. damage .. " damage to " .. tostring(target))
    -- Return unmodified damage (could be modified here)
    return damage
end

-- Called on combat start
function onCombatStart(enemy)
    print("Combat started with " .. tostring(enemy))
    return true
end

-- Return success
return true
