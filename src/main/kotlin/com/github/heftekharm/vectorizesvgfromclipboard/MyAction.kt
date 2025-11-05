package com.github.heftekharm.vectorizesvgfromclipboard

import com.android.ide.common.vectordrawable.Svg2Vector
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.module.Module
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import com.intellij.ui.components.JBList
import org.jetbrains.android.facet.AndroidFacet
import java.awt.BorderLayout
import java.io.File
import java.io.FileOutputStream
import javax.swing.JComponent
import javax.swing.JPanel

class MyAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    override fun actionPerformed(e: AnActionEvent) {
        println("actionPerformed")
        val project: Project? = e.project
        val psiFile: PsiFile? = e.getData(CommonDataKeys.PSI_FILE)

        println("actionPerformed  PsiFile ${psiFile?.virtualFile?.path}")
        println("actionPerformed Project ${project?.name}")
        println("actionPerformed Project ${project?.basePath}")


        if (project == null || psiFile == null) {
            return
        }

        var modules = ModuleManager.getInstance(project).modules.toList()
            .filter { module ->
                AndroidFacet.getInstance(module) != null
            }
            .filter { module ->
                val name = module.name.lowercase()
                !name.endsWith(".androidtest") &&
                        !name.endsWith(".test") &&
                        !name.endsWith(".main") &&
                        !name.endsWith(".unittest") &&
                        !name.endsWith(".instrumentedtest")
            }


        val selectedModule = ModuleSelectionDialog(project, modules).showAndGetSelected() ?: return


        val input = psiFile.virtualFile
        println("$selectedModule")
        
        val androidFacet = AndroidFacet.getInstance(selectedModule)
        if (androidFacet == null) {
            com.intellij.openapi.ui.Messages.showErrorDialog(
                project,
                "Selected module does not have Android facet",
                "Error"
            )
            return
        }

        val moduleRoot = ModuleRootManager.getInstance(selectedModule).contentRoots.firstOrNull()
        if (moduleRoot == null) {
            com.intellij.openapi.ui.Messages.showErrorDialog(
                project,
                "Cannot find module root path",
                "Error"
            )
            return
        }

        val drawableDir = File(moduleRoot.path, "src/main/res/drawable")
        if (!drawableDir.exists()) {
            drawableDir.mkdirs()
        }

        val outName = input.name.replace("-", "_").replace(".svg", ".xml")
        val outputFile = File(drawableDir, outName)
        
        val out = FileOutputStream(outputFile)



        Svg2Vector.parseSvgToXml(
            java.nio.file.Path.of(input.path),
            out
        )


        com.intellij.openapi.ui.Messages.showMessageDialog(
            project,
            "Success",
            "Result",
            com.intellij.openapi.ui.Messages.getInformationIcon()
        )
    }



    override fun update(e: AnActionEvent) {

        val project: Project? = e.project
        val psiFile: PsiFile? = e.getData(CommonDataKeys.PSI_FILE)


        println("update  PsiFile ${psiFile?.virtualFile?.path}")
        println("update Project ${project?.name}")
        println("update Project ${project?.basePath}")

        // The action is hidden by default
        e.presentation.isEnabledAndVisible = false

        // Check 1: Must be a file in a project
        if (project == null || psiFile == null) {
            return
        }

        // Check 2: Check the file extension
        val virtualFile: VirtualFile? = psiFile.virtualFile
        if (virtualFile != null && virtualFile.extension.equals("svg", ignoreCase = true)) {
            // The file is a .svg, so enable and make the action visible
            e.presentation.isEnabledAndVisible = true
        }

        // You can also change the name dynamically if needed
        // e.presentation.text = "My SVG Tool for ${virtualFile?.name}"
    }


    class ModuleSelectionDialog(
        project: Project,
        private val modules: List<Module>
    ) : DialogWrapper(project, true) {


        private val moduleList = JBList(modules)

        init {
            title = "Choose Module"
            init()

        }

        override fun createCenterPanel(): JComponent {
            val panel = JPanel(BorderLayout())
            panel.add(com.intellij.ui.ScrollPaneFactory.createScrollPane(moduleList), BorderLayout.CENTER)
            return panel
        }

        override fun getPreferredFocusedComponent() = moduleList


        fun showAndGetSelected(): Module? {
            return if (showAndGet()) moduleList.selectedValue else null
        }

    }


}

