import Button from 'element-ui/lib/button'
import ButtonGroup from 'element-ui/lib/button-group'
import Collapse from 'element-ui/lib/collapse'
import CollapseItem from 'element-ui/lib/collapse-item'
import Dialog from 'element-ui/lib/dialog'
import Image from 'element-ui/lib/image'
import Input from 'element-ui/lib/input'
import Popover from 'element-ui/lib/popover'
import Upload from 'element-ui/lib/upload'
import installElement from './install'
import 'element-ui/lib/theme-chalk/button.css'
import 'element-ui/lib/theme-chalk/button-group.css'
import 'element-ui/lib/theme-chalk/collapse.css'
import 'element-ui/lib/theme-chalk/collapse-item.css'
import 'element-ui/lib/theme-chalk/dialog.css'
import 'element-ui/lib/theme-chalk/image.css'
import 'element-ui/lib/theme-chalk/input.css'
import 'element-ui/lib/theme-chalk/popover.css'
import 'element-ui/lib/theme-chalk/upload.css'

installElement([
  Button, ButtonGroup, Collapse, CollapseItem, Dialog,
  Image, Input, Popover, Upload
])
