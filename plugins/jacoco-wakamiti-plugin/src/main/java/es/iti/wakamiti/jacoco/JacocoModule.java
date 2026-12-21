/*
 * Copyright (c) 2022-2026 Instituto Tecnológico de Informática (ITI)
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package es.iti.wakamiti.jacoco;


import java.nio.file.Path;
import java.util.List;


/**
 * A module of the coverage report: the class roots analyzed and the source roots
 * linked from its own view.
 *
 * @param classes root directories searched recursively for analyzed {@code .class} files
 * @param sources root directories searched for the Java sources linked in the module view
 */
public record JacocoModule(
        List<Path> classes,
        List<Path> sources
) {

}
