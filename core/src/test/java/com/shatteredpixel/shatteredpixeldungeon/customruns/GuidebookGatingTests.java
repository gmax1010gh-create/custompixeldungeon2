package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.watabou.noosa.Game;
import com.watabou.utils.GameSettings;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifies that Dungeon.isOriginalGame() and Document.ADVENTURERS_GUIDE gating
 * restrict the Guidebook to original game runs (slots 1-6) and block it on
 * Custom (101-105), Randomizer (201-205), and Modded (301-305) runs.
 */
public class GuidebookGatingTests {

    private Application prevApp;
    private String prevGameVersion;
    private Map<String, Boolean> boolPrefs;

    private int prevSlot;
    private boolean prevModdedRun;
    private boolean prevRandomizerRun;
    private CustomRunConfig prevConfig;

    @Before
    public void setUp() {
        prevApp = Gdx.app;
        prevGameVersion = Game.version;
        if (Game.version == null) {
            Game.version = "test";
        }
        prevSlot = GamesInProgress.curSlot;
        prevModdedRun = Dungeon.moddedRun;
        prevRandomizerRun = Dungeon.randomizerRun;
        prevConfig = Dungeon.customRunConfig;

        boolPrefs = new HashMap<>();
        Application mockApp = mock(Application.class);
        Preferences mockPrefs = mock(Preferences.class);
        when(mockApp.getPreferences(anyString())).thenReturn(mockPrefs);
        when(mockPrefs.getBoolean(anyString(), anyBoolean())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            boolean def = inv.getArgument(1);
            return boolPrefs.getOrDefault(key, def);
        });
        when(mockPrefs.getString(anyString(), anyString())).thenAnswer(inv -> inv.getArgument(1));
        Gdx.app = mockApp;
        GameSettings.set(mockPrefs);

        resetRunState();
    }

    @After
    public void tearDown() {
        Document.unload();
        resetRunState();
        GamesInProgress.curSlot = prevSlot;
        Dungeon.moddedRun = prevModdedRun;
        Dungeon.randomizerRun = prevRandomizerRun;
        Dungeon.customRunConfig = prevConfig;
        Game.version = prevGameVersion;
        GameSettings.set(null);
        Gdx.app = prevApp;
    }

    private void resetRunState() {
        boolPrefs.clear();
        GamesInProgress.curSlot = GamesInProgress.NORMAL_SLOT_START;
        Dungeon.moddedRun = false;
        Dungeon.randomizerRun = false;
        Dungeon.customRunConfig = null;
        Customizations.clearActive();
        Document.unload();
    }

    @Test
    public void testOriginalGameSlotsAllowed() {
        for (int slot = GamesInProgress.NORMAL_SLOT_START; slot <= GamesInProgress.NORMAL_SLOT_END; slot++) {
            resetRunState();
            GamesInProgress.curSlot = slot;
            assertTrue("Normal slot " + slot + " should be original game", Dungeon.isOriginalGame());
        }
    }

    @Test
    public void testTitleScreenDefaultAllowedWhenNoModeActive() {
        resetRunState();
        GamesInProgress.curSlot = 0;
        assertTrue("Uninitialized slot with no mode flags should allow original UI", Dungeon.isOriginalGame());
    }

    @Test
    public void testCustomSlotsBlockedEvenWithNullConfig() {
        for (int slot = GamesInProgress.CUSTOM_SLOT_START; slot <= GamesInProgress.CUSTOM_SLOT_END; slot++) {
            resetRunState();
            GamesInProgress.curSlot = slot;
            assertFalse("Custom slot " + slot + " must not be original game", Dungeon.isOriginalGame());
        }
    }

    @Test
    public void testRandomizerSlotsBlockedEvenWithNullConfig() {
        for (int slot = GamesInProgress.RANDOMIZER_SLOT_START; slot <= GamesInProgress.RANDOMIZER_SLOT_END; slot++) {
            resetRunState();
            GamesInProgress.curSlot = slot;
            assertFalse("Randomizer slot " + slot + " must not be original game", Dungeon.isOriginalGame());
        }
    }

    @Test
    public void testModdedSlotsBlocked() {
        for (int slot = GamesInProgress.MODDED_SLOT_START; slot <= GamesInProgress.MODDED_SLOT_END; slot++) {
            resetRunState();
            GamesInProgress.curSlot = slot;
            assertFalse("Modded slot " + slot + " must not be original game", Dungeon.isOriginalGame());
        }
    }

    @Test
    public void testModeFlagsBlockOriginalGameEvenOnNormalSlot() {
        resetRunState();
        boolPrefs.put(SPDSettings.KEY_CUSTOM_MODE, true);
        assertFalse("customMode flag must block original game", Dungeon.isOriginalGame());

        resetRunState();
        boolPrefs.put(SPDSettings.KEY_RANDOMIZER_MODE, true);
        assertFalse("randomizerMode flag must block original game", Dungeon.isOriginalGame());

        resetRunState();
        boolPrefs.put(SPDSettings.KEY_MODDED_MODE, true);
        assertFalse("moddedMode flag must block original game", Dungeon.isOriginalGame());

        resetRunState();
        Dungeon.moddedRun = true;
        assertFalse("Dungeon.moddedRun must block original game", Dungeon.isOriginalGame());

        resetRunState();
        Dungeon.randomizerRun = true;
        assertFalse("Dungeon.randomizerRun must block original game", Dungeon.isOriginalGame());

        resetRunState();
        CustomRunConfig cfg = new CustomRunConfig();
        cfg.isCustomRun = true;
        Dungeon.customRunConfig = cfg;
        assertFalse("CustomRunConfig.isCustomRun must block original game", Dungeon.isOriginalGame());
    }

    @Test
    public void testAdventurersGuideDocumentBlockedOutsideOriginalGame() {
        GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
        assertFalse(Document.ADVENTURERS_GUIDE.findPage(Document.GUIDE_INTRO));
        assertFalse(Document.ADVENTURERS_GUIDE.isPageFound(Document.GUIDE_INTRO));
        assertFalse(Document.ADVENTURERS_GUIDE.readPage(Document.GUIDE_INTRO));
        assertFalse(Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_INTRO));

        GamesInProgress.curSlot = GamesInProgress.RANDOMIZER_SLOT_START;
        assertFalse(Document.ADVENTURERS_GUIDE.findPage(Document.GUIDE_SEARCHING));
        assertFalse(Document.ADVENTURERS_GUIDE.isPageFound(Document.GUIDE_SEARCHING));

        GamesInProgress.curSlot = GamesInProgress.MODDED_SLOT_START;
        assertFalse(Document.ADVENTURERS_GUIDE.findPage(Document.GUIDE_FOOD));
        assertFalse(Document.ADVENTURERS_GUIDE.isPageFound(Document.GUIDE_FOOD));

        // Original game still works normally
        GamesInProgress.curSlot = GamesInProgress.NORMAL_SLOT_START;
        assertTrue(Document.ADVENTURERS_GUIDE.findPage(Document.GUIDE_INTRO));
        assertTrue(Document.ADVENTURERS_GUIDE.isPageFound(Document.GUIDE_INTRO));
        assertTrue(Document.ADVENTURERS_GUIDE.readPage(Document.GUIDE_INTRO));
        assertTrue(Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_INTRO));
    }

    @Test
    public void testAlchemyGuideRemainsAccessibleOutsideOriginalGame() {
        GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
        assertTrue(Document.ALCHEMY_GUIDE.findPage("Potions"));
        assertTrue(Document.ALCHEMY_GUIDE.isPageFound("Potions"));
        assertTrue(Document.ALCHEMY_GUIDE.readPage("Potions"));
        assertTrue(Document.ALCHEMY_GUIDE.isPageRead("Potions"));
    }
}
