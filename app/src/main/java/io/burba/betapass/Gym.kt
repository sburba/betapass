package io.burba.betapass

data class Gym(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 500f // meters
)

val gyms = listOf(
    Gym("berkeley_ironworks", "Berkeley Ironworks", 37.8509734, -122.292576),
    Gym("the_oaks", "The Oaks", 37.891571, -122.278000),
    Gym("team_training_center", "Team Training Center", 37.851550, -122.292681),
    Gym("verdigo_boulders", "Verdigo Boulders", 34.1835144, -118.3109307),
    Gym("diablo_rock_gym", "Diablo Rock Gym", 37.9647424, -122.0529983),
    Gym("cliffs_of_id", "Cliffs of Id", 34.033098, -118.370744),
    Gym("metalmark", "MetalMark", 36.790513, -119.751928),
    Gym("hollywood_boulders", "Hollywood Boulders", 34.0913422, -118.318188),
    Gym("la_boulders", "LA Boulders", 34.0389764, -118.2344526),
    Gym("great_western_power_co", "Great Western Power Co.", 37.8098386, -122.2701542),
    Gym("pacific_pipe", "Pacific Pipe", 37.8156283, -122.2887373),
    Gym("the_post", "The Post", 34.164929, -118.150256),
    Gym("hyperion", "Hyperion", 37.484285, -122.214439),
    Gym("sacramento_pipeworks", "Sacramento Pipeworks", 38.588626, -121.480841),
    Gym("dogpatch_boulders", "Dogpatch Boulders", 37.7567012, -122.3877444),
    Gym("mission_cliffs", "Mission Cliffs", 37.7609759, -122.4125139),
    Gym("the_studio", "The Studio", 37.3302118, -121.8859576),
    Gym("class_5", "Class 5", 33.84925600142368, -118.35149110352283),
)