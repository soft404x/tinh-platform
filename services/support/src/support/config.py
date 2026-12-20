from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    db_url: str = "postgresql+psycopg://support:support@localhost:5434/support"
    ollama_url: str = "http://localhost:11434"
    embedding_model: str = "bge-m3"
    match_threshold: float = 0.65
    admin_key: str = ""
    
settings = Settings()