-- Damage Modifier Mod
-- Reduces incoming hero damage by 20% using the HERO_TAKE_DAMAGE hook.

local DAMAGE_REDUCTION = 0.20

function onLoad()
    spd.log("INFO", "Damage Modifier loaded (-20% incoming hero damage)")
    return true
end

function onHeroTakeDamage(ctx)
    local damage = (ctx and ctx.damage) or 0
    if damage <= 0 then
        return { damage = damage }
    end

    local reduced = math.floor(damage * (1.0 - DAMAGE_REDUCTION))
    if reduced < 1 then
        reduced = 1
    end

    local saved = damage - reduced
    if saved > 0 then
        spd.log("DEBUG", "Reduced damage: " .. damage .. " -> " .. reduced .. " (-" .. saved .. ")")
    end

    return {
        modifications = {
            damage = reduced
        }
    }
end

return true
