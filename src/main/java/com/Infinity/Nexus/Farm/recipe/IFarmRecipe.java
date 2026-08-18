package com.Infinity.Nexus.Farm.recipe;

import java.util.List;

/**
 * Contrato comum de uma receita de farm, independente do tipo.
 * <p>
 * Permite que o manager, o overlay e o JEI consumam receitas de qualquer farm
 * (nativas ou de addons) sem acoplar a classes de receita específicas.
 * Toda receita de farm deve implementar esta interface.
 */
public interface IFarmRecipe {

    /**
     * Tier mínimo da farm para usar esta receita.
     */
    int tier();

    /**
     * Energia gasta por operação (aceita números quebrados).
     */
    double energy();

    /**
     * Quantidade gerada por operação (0.3 = 30% acumulativo, 4.4 = 440%).
     */
    double count();

    /**
     * Inputs de item da receita (com chance de consumo).
     */
    List<FarmIngredient> inputs();

    /**
     * Outputs de item da receita (com chance de geração).
     */
    List<FarmOutput> outputs();

    /**
     * Inputs de fluido da receita (com chance de consumo).
     */
    default List<FluidInput> fluidInputs() {
        return List.of();
    }

    /**
     * Outputs de fluido da receita (com chance de geração).
     */
    default List<FluidOutput> fluidOutputs() {
        return List.of();
    }
}