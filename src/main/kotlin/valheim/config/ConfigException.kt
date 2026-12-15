package valheim.config

/** Raised for a configuration problem that should stop the bot with a clear message. */
class ConfigException(message: String) : RuntimeException(message)
