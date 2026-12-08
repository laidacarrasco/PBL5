"""HemoNet forecast microservice (STUB).

Returns mock predictions with the agreed contract so Web/Node-RED can integrate
before the real model is ready. The AI team replaces `predict()`.
"""
from fastapi import FastAPI, Query

app = FastAPI(title="HemoNet Forecast", version="0.1.0")


@app.get("/health")
def health():
    return {"status": "UP"}


def predict(province: str, group: str, weeks: int) -> list[dict]:
    # TODO(AI): replace with the trained model
    return [{"week": i + 1, "expectedDemand": 40, "expectedSupply": 35} for i in range(weeks)]


@app.get("/forecast")
def forecast(province: str = Query(...), group: str = Query(...), weeks: int = Query(4, ge=1, le=12)):
    predictions = predict(province, group, weeks)
    shortage = any(p["expectedSupply"] < p["expectedDemand"] for p in predictions)
    return {"province": province, "group": group, "predictions": predictions, "shortageRisk": shortage}
