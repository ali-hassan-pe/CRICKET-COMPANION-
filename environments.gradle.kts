// Placeholder environments for the template. Add your API endpoints and secrets when creating a new project.
extra["stg"] = mapOf(
    "apiBaseUrl" to "https://api.example.com/stg/",
    "apiKey" to "your-staging-api-key"
)

extra["prod"] = mapOf(
    "apiBaseUrl" to "https://api.example.com/",
    "apiKey" to "your-production-api-key"
)

extra["environments"] = mapOf(
    "stg" to extra["stg"],
    "prod" to extra["prod"]
)
