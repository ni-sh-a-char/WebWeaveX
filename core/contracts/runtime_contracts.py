from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
from typing import Any, Dict, List, Optional


class RuntimePhase(str, Enum):
    INGESTION = "ingestion"
    EXECUTION = "execution"
    SEMANTIC = "semantic"
    CAUSALITY = "causality"
    SYNCHRONIZATION = "synchronization"
    MEMORY = "memory"
    RECONSTRUCTION = "reconstruction"
    GRAPH = "graph"


@dataclass(frozen=True)
class UniversalInput:
    """Canonical ingress descriptor for the runtime pipeline."""

    source: str
    source_type: str = "auto"
    url: str = ""
    path: str = ""
    session: Optional[Dict[str, Any]] = None
    options: Dict[str, Any] = field(default_factory=dict)
    tick: int = 0
    previous_session: Optional[str] = None

    def __init__(
        self,
        source: str,
        source_type: str = "auto",
        url: str = "",
        path: str = "",
        session: Optional[Dict[str, Any]] = None,
        options: Optional[Dict[str, Any]] = None,
        tick: int = 0,
        previous_session: Optional[str] = None,
        **kwargs: Any,
    ) -> None:
        if "sourceType" in kwargs and source_type == "auto":
            source_type = str(kwargs.pop("sourceType"))
        if kwargs:
            unknown = ", ".join(sorted(kwargs))
            raise TypeError(f"UniversalInput.__init__() got unexpected keyword argument(s): {unknown}")
        object.__setattr__(self, "source", source)
        object.__setattr__(self, "source_type", source_type)
        object.__setattr__(self, "url", url)
        object.__setattr__(self, "path", path)
        object.__setattr__(self, "session", session)
        object.__setattr__(self, "options", dict(options or {}))
        object.__setattr__(self, "tick", tick)
        object.__setattr__(self, "previous_session", previous_session)

    def to_dict(self) -> Dict[str, Any]:
        return {
            "source": self.source,
            "source_type": self.source_type,
            "url": self.url,
            "path": self.path,
            "session": self.session or {},
            "options": dict(sorted(self.options.items())),
            "tick": self.tick,
            "bounded": True,
        }
