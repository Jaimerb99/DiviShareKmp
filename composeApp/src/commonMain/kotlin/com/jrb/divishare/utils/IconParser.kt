package com.jrb.divishare.presentation.model

import com.jrb.divishare.domain.model.DEFAULT_GROUP_ICON
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource

enum class GroupIcon(
    val key: String,
    val drawable: DrawableResource
) {
    GENERAL(DEFAULT_GROUP_ICON, Res.drawable.ic_project_two_people),
    AIRPLANE("airplane", Res.drawable.ic_project_airplane),
    BAG("bag", Res.drawable.ic_project_bag),
    BANDAIDS("bandaids", Res.drawable.ic_project_bandaids),
    BANNER("banner", Res.drawable.ic_project_banner),
    BEER("beer", Res.drawable.ic_project_beer),
    CAKE("cake", Res.drawable.ic_project_cake),
    CAR("car", Res.drawable.ic_project_car),
    CLOUD("cloud", Res.drawable.ic_project_cloud),
    COCKTAIL("cocktail", Res.drawable.ic_project_cocktail),
    COCONUT_TREE("coconut_tree", Res.drawable.ic_project_coconut_tree),
    CONFETTI("confetti", Res.drawable.ic_project_confetti),
    CROSS("cross", Res.drawable.ic_project_cross),
    GIFT("gift", Res.drawable.ic_project_gift),
    ICE_CUBE("ice_cube", Res.drawable.ic_project_ice_cube),
    LUGGAGE("luggage", Res.drawable.ic_project_luggage),
    PAPERS("papers", Res.drawable.ic_project_papers),
    PIE("pie", Res.drawable.ic_project_pie),
    PILLS("pills", Res.drawable.ic_project_pills),
    PIZZA("pizza", Res.drawable.ic_project_pizza),
    SUN("sun", Res.drawable.ic_project_sun),
    SUNGLASSES("sunglasses", Res.drawable.ic_project_sunglasses),
    SYRINGE("syringe", Res.drawable.ic_project_syringe),
    WATER_DROP("water_drop", Res.drawable.ic_project_water_drop);

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String?): GroupIcon = byKey[key] ?: GENERAL
    }
}

fun String?.toGroupIcon(): DrawableResource = GroupIcon.fromKey(this).drawable