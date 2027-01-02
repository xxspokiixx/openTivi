# More like this from IMDb recommendations (Movies, Shows, XuGar, Strorrent)

Objective: replace same-category "More like this" rows with online recommendations from IMDb
(and keep same-category as fallback when IMDb has no match or is unreachable).
Branch: `feat/ui-ux-overhaul-stremio`. Runner: JDK 21 gradle wrapper. QA devices: P610 and Shield only.

## Specs
S1. User request (verbatim): "antes del commit, push y release trabaj en esto:
los 'more like this' que los busque de imdb y / o internet como foros de reddit. Ahorita muestra de la misma categoria.

Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
S2. Movies/Shows detail dialogs fetch IMDb "More like this" for the current title (resolve IMDb id via Cinemeta search using playlist title, provider original title, and year), match suggested titles to local playlist items of the same type, and show those in suggestion order; fall back to same-category list when no suggestion matches or the fetch fails.
S3. XuGar Movies/Series dialogs fetch IMDb "More like this" and match by name or alias among same-type items (series seasons collapsed, current series excluded); fall back to same-category when no match.
S4. Strorrent meta dialog ranks its catalog "More like this" items by IMDb "More like this" for the title's IMDb id, keeping remaining catalog items as filler.
S5. No new permissions/dependencies; network failures degrade silently to the previous behavior. Unit tests cover title normalization, matching, ranking, and IMDb payload parsing.

## Tasks
T1 (S2-S5): ImdbSimilar repository (GraphQL moreLikeThisTitles + Cinemeta id lookup + cache), matching helpers, UI wiring, unit tests.
T2 (S1): QA on P610 and Shield, commit, push, release.

## Log
L1 (2027-01-01): quoted in S1.
L2 (2027-01-01): Implemented `ImdbSimilar` (https://api.graphql.imdb.com/ `moreLikeThisTitles(first: 40)`, per-id cache; IMDb id via StremioClient.resolveImdbId; provider `o_name` remembered in PlaylistRepository.resolveOriginalTitle), `VodSimilar.kt` normalization/matching (`rankBySimilarTitles`, `similarMoviesOnline`, `similarSeriesOnline`, `similarXugarOnline`, `similarStremio(suggestions)`), TvPlayerViewModel `inspectedMovieSimilar`/`inspectedSeriesSimilar` with fallback same-category, VodXugarScreen and StrorrentScreen LaunchedEffect fetches, unit tests in VodSimilarTest. Probed sources on P610: IMDb GraphQL works; Reddit search JSON returns 403 "blocked by network security"; TMDb/Trakt/JW blocked or keyed; chose IMDb GraphQL only.
L3 (2027-01-01): P610 QA (devDebug): Movies "Eddington" -> Bugonia, The Smashing Machine, Weapons, Sorry Baby, Friendship; "Juego sucio" (Play Dirty) -> The Running Man, Roofman, Good Fortune, Flight/Risk, Normal; clicking The Running Man recalculated -> Roofman, Mercy, SEND HELP, Bugonia, How to Make a Killing; "En la linea de fuego" (provider title mislabels a 2025 film) had no match -> same-category fallback. Shows "Z Nation" -> Fear the Walking Dead, Daybreak, Reality Z, Daryl Dixon, Dead City. XuGar Series "Tulsa King T4" -> El padrino de Harlem T4; switching to it recalculated -> Hombre en llamas T1 etc. XuGar movie "Batman v Superman" had no local title match -> same-category fallback. Strorrent "King" dialog shows More like this row (ranking unit-tested). Tests VodSimilarTest green. Shield still `unauthorized` on 192.168.100.22:5555.
