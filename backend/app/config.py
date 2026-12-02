from functools import lru_cache
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    api_key: str = ""
    database_path: str = "./data/pika.db"
    check_interval_minutes: int = 30
    agent_reach_command: str = "agent-reach"
    cors_origins: str = ""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_prefix="PIKA_",
        case_sensitive=False,
        extra="ignore",
    )

    @property
    def cors_origin_list(self) -> list[str]:
        return [x.strip() for x in self.cors_origins.split(",") if x.strip()]


@lru_cache
def get_settings() -> Settings:
    return Settings()
