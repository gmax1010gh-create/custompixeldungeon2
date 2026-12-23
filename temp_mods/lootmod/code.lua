-- Better Loot Mod
-- Boosts mob loot drop rate and logs generated item drops.

local DROP_RATE_MULTIPLIER = 1.25

function onLoad()
    spd.modifyDropRate(DROP_RATE_MULTIPLIER)
    spd.log("INFO", "Better Loot loaded (drop rate x" .. tostring(DROP_RATE_MULTIPLIER) .. ")")
    return true
end

function onItemDrop(ctx)
    local itemClass = (ctx and ctx.itemClass) or "Item"
    local depth = (ctx and ctx.depth) or spd.getCurrentDepth()
    spd.log("DEBUG", "Dropped " .. tostring(itemClass) .. " on depth " .. tostring(depth))
    return true
end

return true
