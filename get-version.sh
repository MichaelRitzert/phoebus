grep -m1 version pom.xml | sed -re 's! *</?version>!!g' -e 's/-SNAPSHOT//'
