/**
 * Copyright (C) 2014 Esup Portail http://www.esup-portail.org
 * @Author (C) 2012 Julien Gribonvald <julien.gribonvald@recia.fr>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *                 http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.esupportail.publisher.web.rest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StaticRedirectionController {

    @GetMapping("/")
    public String root() {
        return "redirect:/ui/";
    }

    // real redirect, not a forward: the browser must see the trailing slash
    // before Vue Router's createWebHistory(BASE_URL) resolves the route against it
    @GetMapping("/ui")
    public String uiRedirect() {
        return "redirect:/ui/";
    }

    @GetMapping("/ui/")
    public String index() {
        return "forward:/ui/index.html";
    }
}
