package com.csci410.mixlab.model;

/** A remix style shown as a card on panel 2, with the AI's match score (0..1). */
public class StyleOption {
    private final String name;
    private final String description;
    private final MixRecipe recipe;
    private float match;

    public StyleOption(String name, String description, MixRecipe recipe) {
        this.name = name;
        this.description = description;
        this.recipe = recipe;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public MixRecipe getRecipe() { return recipe; }
    public float getMatch() { return match; }
    public void setMatch(float match) { this.match = match; }
    public int getMatchPercent() { return Math.round(match * 100f); }
}
