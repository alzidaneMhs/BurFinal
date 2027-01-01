"""Calculates where the terrains of a seed are, without a server. Uses the same random numbers as Minecraft."""

import hashlib

import numpy

from .noise import perlin

MASK = (1 << 64) - 1


def mixed(value):
    value = (value ^ value >> 30) * 0xBF58476D1CE4E5B9 & MASK
    value = (value ^ value >> 27) * 0x94D049BB133111EB & MASK
    return value ^ value >> 31


def rotated(value, bits):
    return (value << bits | value >> 64 - bits) & MASK


class Random:
    """Xoroshiro128++, with the few methods that noises need."""

    def __init__(self, low, high):
        self.low, self.high = low, high

    @classmethod
    def of(cls, seed):
        low = (seed & MASK) ^ 0x6A09E667F3BCC909
        return cls(mixed(low), mixed(low + 0x9E3779B97F4A7C15 & MASK))

    def long(self):
        low, high = self.low, self.high
        result = rotated(low + high & MASK, 17) + low & MASK
        high ^= low
        self.low, self.high = rotated(low, 49) ^ high ^ (high << 21 & MASK), rotated(high, 28)
        return result

    def below(self, bound):
        product = (self.long() & 0xFFFFFFFF) * bound
        while product & 0xFFFFFFFF < (1 << 32) % bound:
            product = (self.long() & 0xFFFFFFFF) * bound
        return product >> 32

    def named(self, name):
        """A new source for a name, from a pair of numbers that has to be taken with fork()."""
        digest = hashlib.md5(name.encode()).digest()
        return Random(int.from_bytes(digest[:8]) ^ self.low, int.from_bytes(digest[8:]) ^ self.high)

    def fork(self):
        return Random(self.long(), self.long())

    # The two methods of NumPy that perlin() uses.
    def uniform(self, low, high, count):
        self.shift = [(self.long() >> 11) * 2.0 ** -53 * high for _ in range(count)]
        return self.shift

    def permutation(self, count):
        order = list(range(count))
        for index in range(count):
            other = index + self.below(count - index)
            order[index], order[other] = order[other], order[index]
        return numpy.array(order)


class Octave:
    """Minecraft takes the shift first and the permutation after it, perlin() asks the other way round."""

    def __init__(self, random):
        self.shift, self.order = random.uniform(0, 256, 3), random.permutation(256)

    def permutation(self, _):
        return self.order

    def uniform(self, *_):
        return self.shift


def noise(seed, name, settings, x, z):
    random = Random.of(seed).fork().named(name)
    first, amplitudes = settings["firstOctave"], settings["amplitudes"]
    used = [index for index, amplitude in enumerate(amplitudes) if amplitude]
    count, total = len(amplitudes), 0
    for scale in (1, 1.0181268882175227):
        octaves = random.fork()
        for index in used:
            frequency = 2.0 ** (first + index) * scale
            strength = amplitudes[index] * 2.0 ** (count - 1 - index) / (2.0 ** count - 1)
            total = total + strength * perlin(Octave(octaves.named(f"octave_{first + index}")), x * frequency, z * frequency)
    return total / 6 / (0.1 * (1 + 1 / (max(used) - min(used) + 1)))


def cells(seed, plan, x, z):
    """The number of the cell at every position, in the order of plan.parameters()."""
    rows, columns = (noise(seed, f"burfinal:{name}", plan.settings, x, z) for name in plan.noises)
    result = numpy.full(x.shape, -1)
    for index, (_, (low, high), (left, right)) in enumerate(plan.parameters()):
        result[(rows >= low) & (rows < high) & (columns >= left) & (columns < right)] = index
    return result


def depths(area):
    """How many steps every place is away from another cell."""
    result = numpy.zeros(area.shape, int)
    inside = numpy.ones(area.shape, bool)
    while inside.any():
        same = numpy.ones(area.shape, bool)
        same[[0, -1]] = same[:, [0, -1]] = False
        for axis in (0, 1):
            for step in (1, -1):
                same &= (numpy.roll(area, step, axis) == area) & numpy.roll(inside, step, axis)
        inside &= same
        result += inside
    return result


def centers(seed, plan, reach=6000, step=32):
    """For every terrain: the middle of its widest place near the origin, how far it is from the border, and its share."""
    side = numpy.arange(-reach, reach, step)
    x, z = numpy.meshgrid(side, side)
    area = cells(seed, plan, x.astype(float), z.astype(float))
    far = depths(area)
    result = {}
    for index, (cell, _, _) in enumerate(plan.parameters()):
        mine = area == index
        if mine.any():
            at = numpy.unravel_index(numpy.where(mine, far, -1).argmax(), area.shape)
            result[cell["id"]] = (int(x[at]), int(z[at]), int(far[at]) * step, float(mine.mean()))
    return result
