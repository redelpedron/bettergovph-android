package io.github.redelpedron.bettergovlite.data

/**
 * Branches of the government directory, as Meilisearch filters. Departments
 * carry `office_name`, executive offices `office`; everything else (bodies,
 * courts, legislators) has only `name`.
 */
enum class DirectoryFilter(val expression: String) {
    All("type = \"directory_item\""),
    Departments("type = \"directory_item\" AND office_name EXISTS"),
    Executive("type = \"directory_item\" AND office EXISTS"),
    Websites("type = \"website\""),
}
