-- Better Loot Mod
-- Demonstrates item drop modification and quality upgrades

-- Configuration
local QUALITY_BOOST = 0.25  -- 25% quality increase
local DROP_RATE_MULTIPLIER = 1.0  -- No change to drop rate (could be adjusted)

-- Called when the mod is loaded
function onLoad()
    print("Better Loot mod loaded!")
    spd.log("INFO", "Item quality boost: +" .. (QUALITY_BOOST * 100) .. "%")
    return true
end

-- Called when an item is about to drop
function onItemDrop(itemType, quality, depth)
    -- Calculate boosted quality
    local originalQuality = quality
    local boostedQuality = quality + (quality * QUALITY_BOOST)

    -- Round to nearest integer
    boostedQuality = math.floor(boostedQuality + 0.5)

    -- Cap quality at reasonable maximum (e.g., +15)
    if boostedQuality > 15 then
        boostedQuality = 15
    end

    -- Log the upgrade
    if boostedQuality > originalQuality then
        print("Item quality upgraded: " .. originalQuality .. " -> " .. boostedQuality)
        spd.log("DEBUG", "Upgraded " .. tostring(itemType) .. " by +" .. (boostedQuality - originalQuality))
    end

    -- Return the modified quality
    return boostedQuality
end

-- Called when calculating drop chances
function onDropChance(baseChance, mobType)
    -- Apply multiplier to drop chance
    local modifiedChance = baseChance * DROP_RATE_MULTIPLIER

    -- Ensure chance stays in valid range [0, 1]
    if modifiedChance > 1.0 then
        modifiedChance = 1.0
    end

    print("Drop chance: " .. string.format("%.2f%%", baseChance * 100) .. " -> " .. string.format("%.2f%%", modifiedChance * 100))
    return modifiedChance
end

-- Called when a rare item drops
function onRareItemDrop(itemType)
    print("Rare item dropped: " .. tostring(itemType))
    spd.log("INFO", "Player received rare item: " .. tostring(itemType))
    return true
end

-- Called when chest is opened
function onChestOpen(chestType, depth)
    print("Chest opened at depth " .. depth .. " (type: " .. tostring(chestType) .. ")")
    -- Could modify chest contents here
    return true
end

-- Return success
return true
