"""The invented input of the exporter tests now lives in `scripts/graph_parity/facts.py`, where the parity recorder
shares it; this module keeps the old import path working."""

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "scripts"))

from graph_parity.facts import *  # noqa: E402,F401,F403
