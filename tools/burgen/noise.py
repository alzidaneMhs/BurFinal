"""The noise of Minecraft in NumPy, only as exact as needed to know how often a value occurs."""

import functools
import math

import numpy

GRADIENTS = numpy.array([[1, 1, 0], [-1, 1, 0], [1, -1, 0], [-1, -1, 0], [1, 0, 1], [-1, 0, 1], [1, 0, -1], [-1, 0, -1],
                         [0, 1, 1], [0, -1, 1], [0, 1, -1], [0, -1, -1], [1, 1, 0], [0, -1, 1], [-1, 1, 0], [0, -1, -1]])


def perlin(random, x, z):
    order = random.permutation(256)
    shift = random.uniform(0, 256, 3)
    x, z, y = x + shift[0], z + shift[2], shift[1]
    left, front, low = numpy.floor(x).astype(int), numpy.floor(z).astype(int), math.floor(y)
    dx, dz, dy = x - left, z - front, y - low

    def fade(t):
        return t * t * t * (t * (t * 6 - 15) + 10)

    def corner(i, j, k):
        index = order[(order[(order[(left + i) & 255] + low + j) & 255] + front + k) & 255]
        g = GRADIENTS[index & 15]
        return g[..., 0] * (dx - i) + g[..., 1] * (dy - j) + g[..., 2] * (dz - k)

    u, v, w = fade(dx), fade(dy), fade(dz)

    def mix(t, a, b):
        return a + t * (b - a)

    return mix(w, mix(v, mix(u, corner(0, 0, 0), corner(1, 0, 0)), mix(u, corner(0, 1, 0), corner(1, 1, 0))),
               mix(v, mix(u, corner(0, 0, 1), corner(1, 0, 1)), mix(u, corner(0, 1, 1), corner(1, 1, 1))))


def normal_noise(seed, settings, x, z):
    """What minecraft:noise returns for these settings, with other random numbers but the same distribution."""
    random = numpy.random.default_rng(seed)
    first, amplitudes = settings["firstOctave"], settings["amplitudes"]
    used = [index for index, amplitude in enumerate(amplitudes) if amplitude]
    deviation = 0.1 * (1 + 1 / (max(used) - min(used) + 1))
    count = len(amplitudes)
    total = 0
    for scale in (1, 1.0181268882175227):
        for index in used:
            frequency = 2.0 ** (first + index) * scale
            strength = 2.0 ** (count - 1 - index) / (2.0 ** count - 1)
            total = total + amplitudes[index] * strength * perlin(random, x * frequency, z * frequency)
    return total * (1 / 6) / deviation


@functools.cache
def typical(first, amplitudes):
    """A large sample of the values of a noise."""
    values = []
    for seed in range(24):
        side = numpy.linspace(0, 2.0 ** -first * 12, 260)
        x, z = numpy.meshgrid(side, side)
        values.append(normal_noise(seed, {"firstOctave": first, "amplitudes": amplitudes}, x, z).reshape(-1))
    return numpy.concatenate(values)


def limits(settings, weights):
    """Splits the values of a noise into ranges that cover the given shares of the world."""
    shares = numpy.cumsum(weights)[:-1] / sum(weights)
    values = typical(settings["firstOctave"], tuple(settings["amplitudes"]))
    return [round(float(value), 4) for value in numpy.quantile(values, shares)]
