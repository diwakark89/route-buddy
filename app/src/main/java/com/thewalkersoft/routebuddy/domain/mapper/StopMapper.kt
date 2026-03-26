package com.thewalkersoft.routebuddy.domain.mapper

import com.thewalkersoft.routebuddy.data.local.entity.StopEntity
import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * Bi-directional mappers between persistence ([StopEntity]) and domain ([Point]) layers.
 *
 * Single Responsibility: conversion logic isolated from both layers.
 */

fun StopEntity.toPoint(): Point = Point(
    id = id,
    lat = latitude,
    lng = longitude,
    label = addressName
)

fun Point.toStopEntity(sequenceOrder: Int): StopEntity = StopEntity(
    id = id,
    addressName = label,
    latitude = lat,
    longitude = lng,
    sequenceOrder = sequenceOrder
)

fun List<StopEntity>.toPoints(): List<Point> = map { it.toPoint() }

fun List<Point>.toStopEntities(): List<StopEntity> =
    mapIndexed { index, point -> point.toStopEntity(sequenceOrder = index) }

