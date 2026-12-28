"""Style, format names, and functions shared by the two scripts.

Usage of both scripts: SCRIPT.py [FOLDER], a folder with the CSV files, by default ../results.
"""

import csv
import sys
from collections import defaultdict
from math import exp, log
from pathlib import Path
from statistics import mean, median

import seaborn as sns
from matplotlib import pyplot as plt

HERE = Path(__file__).resolve().parent
RESULTS = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent / "results"

sns.set_style("whitegrid")
_P = sns.color_palette("colorblind")

# The color and marker of each format in the network plots
FORMATS = {
    "Jelly (big)": (_P[0], "x"),
    "Jelly (small)": (_P[1], "o"),
    "RDF4J Binary": (_P[2], "s"),
    "Turtle / TriG": (_P[3], "D"),
    "N-Triples / N-Quads": (_P[4], "P"),
    "Jena Binary (Protobuf)": (_P[5], "^"),
    "RDF/XML": (_P[7], "v"),
}


def geomean(values):
    return exp(mean(log(v) for v in values))


def medians(d):
    return {k: median(v) for k, v in d.items()}


def dots(ax, datasets, series, dodge=0.3):
    """One marker per dataset and format. series: format name -> {dataset: value}"""
    n = len(series)
    for i, (name, values) in enumerate(series.items()):
        color, marker = FORMATS[name]
        shift = dodge * (i / (n - 1) - 0.5) if n > 1 else 0
        xs = [x for x, d in enumerate(datasets) if d in values]
        ax.plot(
            [x + shift for x in xs], [values[datasets[x]] for x in xs],
            linestyle=" ", marker=marker, color=color, label=name,
            markersize=5.5 if marker == "D" else 7, markeredgewidth=2 if marker == "x" else 0,
        )
    ax.set_xticks(range(len(datasets)), datasets, rotation=35, ha="right", rotation_mode="anchor")
    ax.set_xlim(-0.6, len(datasets) - 0.4)
    ax.grid(True, which="major")
    sns.despine(ax=ax, left=False, bottom=False)


def save(fig, name):
    # No creation date, so that the file changes only if the plot does
    fig.savefig(HERE / f"{name}.pdf", bbox_inches="tight", metadata={"CreationDate": None})
    print("saved", HERE / f"{name}.pdf")
