package com.enderio.enderio.datagen.common.recipes;

import com.enderio.core.data.recipe.SubRecipeProvider;
import com.enderio.enderio.foundation.tag.EIOTags;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

public class FilterRecipeProvider extends SubRecipeProvider {

    @Override
    public void buildRecipes(RecipeOutput recipeOutput, HolderLookup.Provider registries) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.BASIC_ITEM_FILTER.get())
                .define('P', Items.PAPER)
                .define('H', Items.HOPPER)
                .pattern(" P ")
                .pattern("PHP")
                .pattern(" P ")
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(Items.HOPPER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.ADVANCED_ITEM_FILTER.get())
                .define('P',Items.PAPER)
                .define('Z', EIOItems.Z_LOGIC_CONTROLLER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .pattern("RPR")
                .pattern("PZP")
                .pattern("RPR")
                .unlockedBy("has_ingredient",
                        InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.Z_LOGIC_CONTROLLER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.BIG_ITEM_FILTER.get())
                .define('P', Items.PAPER)
                .define('S', EIOItems.SKELETAL_CONTRACTOR)
                .define('D', EIOTags.Items.DUSTS_OBSIDIAN)
                .pattern("DPD")
                .pattern("PSP")
                .pattern("DPD")
                .unlockedBy("has_ingredient",
                        InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.SKELETAL_CONTRACTOR))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.BIG_ADVANCED_ITEM_FILTER.get())
                .define('S', Items.SHULKER_SHELL)
                .define('F', EIOItems.ADVANCED_ITEM_FILTER)
                .pattern("S")
                .pattern("F")
                .pattern("S")
                .unlockedBy("has_ingredient",
                        InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.ADVANCED_ITEM_FILTER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.LIMITED_ITEM_FILTER.get())
                .define('C', Items.COMPARATOR)
                .define('F', EIOItems.ADVANCED_ITEM_FILTER)
                .pattern("CFC")
                .unlockedBy("has_ingredient",
                        InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.ADVANCED_ITEM_FILTER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.EXISTING_ITEM_FILTER.get())
                .define('C', Items.COMPARATOR)
                .define('F', EIOItems.ADVANCED_ITEM_FILTER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .pattern(" R ")
                .pattern("RFR")
                .pattern(" C ")
                .unlockedBy("has_ingredient",
                        InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.ADVANCED_ITEM_FILTER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.MOD_ID_ITEM_FILTER.get())
                .define('P', Items.PAPER)
                .define('I', EIOItems.YETA_WRENCH)
                .pattern(" P ")
                .pattern("PIP")
                .pattern(" P ")
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.YETA_WRENCH))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.POWER_ITEM_FILTER.get())
                .define('P', Items.PAPER)
                .define('I', EIOItems.CONDUIT_PROBE)
                .pattern(" P ")
                .pattern("PIP")
                .pattern(" P ")
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_PROBE))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, EIOItems.ENCHANTMENT_ITEM_FILTER.get())
                .requires(EIOItems.BASIC_ITEM_FILTER)
                .requires(Items.ENCHANTED_BOOK)
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.BASIC_ITEM_FILTER))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, EIOItems.BIG_ENCHANTMENT_ITEM_FILTER.get())
                .requires(EIOItems.BIG_ITEM_FILTER)
                .requires(Items.ENCHANTED_BOOK)
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.BIG_ITEM_FILTER))
                .save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, EIOItems.BIG_SOUL_FILTER.get())
                .requires(EIOItems.BIG_ITEM_FILTER)
                .requires(EIOItems.SOUL_VIAL)
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.BIG_ITEM_FILTER))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.BASIC_FLUID_FILTER.get())
                .define('P',Items.PAPER)
                .define('B', Items.BUCKET)
                .pattern(" P ")
                .pattern("PBP")
                .pattern(" P ")
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(Items.BUCKET))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EIOItems.BASIC_SOUL_FILTER.get())
            .define('P',Items.PAPER)
            .define('S', EIOItems.SOUL_VIAL)
            .pattern(" P ")
            .pattern("PSP")
            .pattern(" P ")
            .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.SOUL_VIAL))
            .save(recipeOutput);

    }
}
