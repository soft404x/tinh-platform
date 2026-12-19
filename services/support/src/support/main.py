from fastapi import FastAPI

app = FastAPI(title="support")

@app.get("/health")
def health():
    return {"status": "UP"}