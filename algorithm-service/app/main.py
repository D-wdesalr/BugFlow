from __future__ import annotations

from fastapi import FastAPI
from pydantic import BaseModel, Field

from .classifier import classify
from .duplicate import Candidate, detect

app = FastAPI(
    title="BugFlow Algorithm Service",
    description="工单查重与自动分类的独立算法服务",
    version="1.0.0",
)


class IssueText(BaseModel):
    id: int
    issueNo: str | None = None
    title: str = ""
    description: str | None = ""


class DuplicateRequest(BaseModel):
    threshold: float = Field(default=0.8, ge=0.0, le=1.0)
    title: str
    description: str | None = ""
    candidates: list[IssueText] = Field(default_factory=list)


class DuplicateHit(BaseModel):
    id: int
    similarity: float


class DuplicateResponse(BaseModel):
    duplicated: bool
    threshold: float
    candidates: list[DuplicateHit]


class ClassifyRequest(BaseModel):
    title: str
    description: str | None = ""


class ClassifyResponse(BaseModel):
    category: str
    confidence: float


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "bugflow-algorithm"}


@app.post("/detect-duplicate", response_model=DuplicateResponse)
def detect_duplicate(request: DuplicateRequest) -> DuplicateResponse:
    candidates = [
        Candidate(id=item.id, title=item.title, description=item.description)
        for item in request.candidates
    ]
    hits = detect(request.title, request.description, candidates, request.threshold)
    return DuplicateResponse(
        duplicated=bool(hits),
        threshold=request.threshold,
        candidates=[DuplicateHit(id=issue_id, similarity=score) for issue_id, score in hits],
    )


@app.post("/classify", response_model=ClassifyResponse)
def classify_issue(request: ClassifyRequest) -> ClassifyResponse:
    category, confidence = classify(request.title, request.description)
    return ClassifyResponse(category=category, confidence=confidence)
